import SwiftUI

private struct RatioPresetItem: Identifiable {
    let label: String
    let ratios: SubjectRatios
    var id: String { label }
}

struct SubjectRatioEditorView: View {
    @Binding var ratios: SubjectRatios

    private let presets: [RatioPresetItem] = [
        RatioPresetItem(label: "官方 30/42/28", ratios: .official),
        RatioPresetItem(label: "均衡 34/33/33", ratios: .balanced),
        RatioPresetItem(label: "图片强化 50/30/20", ratios: .imageFocus),
        RatioPresetItem(label: "法规强化 20/30/50", ratios: .lawFocus),
        RatioPresetItem(label: "纯专业 0/60/40", ratios: .specOnly),
    ]

    var body: some View {
        let maxSpec = max(100 - ratios.publicPercent, 0)

        VStack(alignment: .leading, spacing: 12) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(presets) { item in
                        let active = ratios == item.ratios
                        Button(action: { ratios = item.ratios }) {
                            Text(item.label)
                                .font(.system(size: 12, weight: active ? .bold : .medium))
                                .foregroundColor(active ? .white : .primary)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 6)
                                .background(active ? AppTheme.tealPrimary : AppTheme.subtleFill)
                                .cornerRadius(8)
                        }
                        .buttonStyle(.plain)
                    }
                }
            }

            RatioStripBarView(ratios: ratios)

            ratioSliderRow(
                label: "公共图片题库",
                percent: ratios.publicPercent,
                maxPercent: 100,
                color: AppTheme.publicBadge,
                enabled: true,
                onChange: { ratios = ratios.withPublicPercent($0) }
            )

            ratioSliderRow(
                label: "专业 · 辐射防护基础",
                percent: ratios.specBasicPercent,
                maxPercent: maxSpec,
                color: AppTheme.basicBadge,
                enabled: maxSpec > 0,
                onChange: { ratios = ratios.withSpecBasicPercent($0) }
            )

            ratioSliderRow(
                label: "专业 · 辐射安全法规",
                percent: ratios.specLawPercent,
                maxPercent: maxSpec,
                color: AppTheme.lawBadge,
                enabled: maxSpec > 0,
                onChange: { ratios = ratios.withSpecLawPercent($0) }
            )

            Text("提示：拖动滑块或点按 ± 微调，三科占比自动保持合计 100%（可设为 0% 排除某科）。")
                .font(.system(size: 12))
                .foregroundColor(.secondary)
        }
    }

    private func ratioSliderRow(
        label: String,
        percent: Int,
        maxPercent: Int,
        color: Color,
        enabled: Bool,
        onChange: @escaping (Int) -> Void
    ) -> some View {
        VStack(spacing: 4) {
            HStack(spacing: 8) {
                Circle().fill(color).frame(width: 9, height: 9)
                Text(label)
                    .font(.system(size: 13.5, weight: .medium))
                Spacer()
                Button(action: { onChange(max(percent - 5, 0)) }) {
                    Image(systemName: "minus.circle.fill")
                        .foregroundColor(enabled && percent > 0 ? color : .secondary.opacity(0.4))
                }
                .disabled(!enabled || percent <= 0)
                .buttonStyle(.plain)

                Text("\(percent)%")
                    .font(.system(size: 14, weight: .bold))
                    .foregroundColor(color)
                    .frame(width: 44, alignment: .center)

                Button(action: { onChange(min(percent + 5, maxPercent)) }) {
                    Image(systemName: "plus.circle.fill")
                        .foregroundColor(enabled && percent < maxPercent ? color : .secondary.opacity(0.4))
                }
                .disabled(!enabled || percent >= maxPercent)
                .buttonStyle(.plain)
            }

            if maxPercent > 0 {
                Slider(
                    value: Binding(
                        get: { Double(percent) },
                        set: { onChange(Int($0.rounded())) }
                    ),
                    in: 0...Double(maxPercent),
                    step: 1
                )
                .accentColor(color)
                .disabled(!enabled)
            }
        }
    }
}

struct RatioStripBarView: View {
    let ratios: SubjectRatios

    var body: some View {
        VStack(spacing: 6) {
            GeometryReader { geo in
                let w = max(geo.size.width, 1)
                let total = max(Double(ratios.publicPercent + ratios.specBasicPercent + ratios.specLawPercent), 1)
                HStack(spacing: 0) {
                    if ratios.publicPercent > 0 {
                        Rectangle()
                            .fill(AppTheme.publicBadge)
                            .frame(width: w * Double(ratios.publicPercent) / total)
                    }
                    if ratios.specBasicPercent > 0 {
                        Rectangle()
                            .fill(AppTheme.basicBadge)
                            .frame(width: w * Double(ratios.specBasicPercent) / total)
                    }
                    if ratios.specLawPercent > 0 {
                        Rectangle()
                            .fill(AppTheme.lawBadge)
                            .frame(width: w * Double(ratios.specLawPercent) / total)
                    }
                }
                .background(AppTheme.subtleFill)
                .cornerRadius(4)
            }
            .frame(height: 8)

            HStack {
                legend(AppTheme.publicBadge, "公共图片 \(ratios.publicPercent)%")
                Spacer()
                legend(AppTheme.basicBadge, "专业基础 \(ratios.specBasicPercent)%")
                Spacer()
                legend(AppTheme.lawBadge, "法律法规 \(ratios.specLawPercent)%")
            }
        }
    }

    private func legend(_ color: Color, _ label: String) -> some View {
        HStack(spacing: 4) {
            Circle().fill(color).frame(width: 7, height: 7)
            Text(label)
                .font(.system(size: 11))
                .foregroundColor(.secondary)
        }
    }
}

struct SubjectRatioSheet: View {
    let initialRatios: SubjectRatios
    let onConfirm: (SubjectRatios) -> Void

    @State private var draft: SubjectRatios
    @Environment(\.dismiss) private var dismiss

    init(initialRatios: SubjectRatios, onConfirm: @escaping (SubjectRatios) -> Void) {
        self.initialRatios = initialRatios
        self.onConfirm = onConfirm
        _draft = State(initialValue: initialRatios)
    }

    var body: some View {
        NavigationView {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    SubjectRatioEditorView(ratios: $draft)

                    if !draft.isOfficialDefault {
                        Button(action: { draft = .official }) {
                            HStack {
                                Image(systemName: "arrow.counterclockwise")
                                Text("恢复官方默认 30% / 42% / 28%")
                            }
                            .font(.system(size: 13.5, weight: .semibold))
                            .foregroundColor(AppTheme.tealPrimary)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .background(AppTheme.tealPrimary.opacity(0.1))
                            .cornerRadius(10)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(16)
            }
            .background(AppTheme.pageBackground.ignoresSafeArea())
            .navigationTitle("调整各科出题占比")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button("取消") { dismiss() }
                }
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("保存") {
                        onConfirm(draft)
                        dismiss()
                    }
                    .font(.system(size: 16, weight: .bold))
                }
            }
        }
        .navigationViewStyle(.stack)
    }
}
