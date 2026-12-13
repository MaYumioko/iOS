import SwiftUI

struct PracticeCountSheet: View {
    let title: String
    let subtitle: String?
    let initialCount: Int
    let maxCount: Int
    let defaultResetCount: Int?
    let allowUnlimited: Bool
    let subjectRatios: SubjectRatios?
    let categoryCaps: [Int]?
    let confirmLabel: String
    let onConfirm: (Int) -> Void

    @State private var draft: Int
    @Environment(\.dismiss) private var dismiss

    private let candidatePresets = [10, 20, 30, 50, 80, 100, 150, 200]

    init(
        title: String = "调节刷题题目数",
        subtitle: String? = nil,
        initialCount: Int,
        maxCount: Int,
        defaultResetCount: Int? = 50,
        allowUnlimited: Bool = false,
        subjectRatios: SubjectRatios? = nil,
        categoryCaps: [Int]? = nil,
        confirmLabel: String = "保存并生效",
        onConfirm: @escaping (Int) -> Void
    ) {
        self.title = title
        self.subtitle = subtitle
        self.initialCount = initialCount
        self.maxCount = max(maxCount, 1)
        self.defaultResetCount = defaultResetCount
        self.allowUnlimited = allowUnlimited
        self.subjectRatios = subjectRatios
        self.categoryCaps = categoryCaps
        self.confirmLabel = confirmLabel
        self.onConfirm = onConfirm

        let safeMax = max(maxCount, 1)
        let effMin = safeMax >= 5 ? 5 : 1
        let start: Int
        if allowUnlimited && (initialCount <= 0 || initialCount >= safeMax) {
            start = safeMax
        } else {
            start = min(max(initialCount, effMin), safeMax)
        }
        _draft = State(initialValue: start)
    }

    private var effectiveMin: Int { maxCount >= 5 ? 5 : 1 }
    private var step: Int { maxCount >= 40 ? 5 : 1 }
    private var isFull: Bool { draft >= maxCount }
    private var presets: [Int] { candidatePresets.filter { $0 >= effectiveMin && $0 < maxCount } }

    var body: some View {
        let breakdown: [Int]? = {
            guard let ratios = subjectRatios, let caps = categoryCaps else { return nil }
            return QuizEngine.computeWeightedPracticeCounts(deckSize: draft, ratios: ratios, caps: caps)
        }()

        NavigationView {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if let subtitle = subtitle, !subtitle.isEmpty {
                        Text(subtitle)
                            .font(.system(size: 13))
                            .foregroundColor(.secondary)
                    }

                    // Quick presets grid
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 4), spacing: 8) {
                        ForEach(presets, id: \.self) { p in
                            let selected = draft == p
                            Button(action: { draft = p }) {
                                Text("\(p)题")
                                    .font(.system(size: 13, weight: selected ? .bold : .medium))
                                    .foregroundColor(selected ? .white : .primary)
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 8)
                                    .background(selected ? AppTheme.tealPrimary : AppTheme.subtleFill)
                                    .cornerRadius(9)
                            }
                            .buttonStyle(.plain)
                        }

                        Button(action: { draft = maxCount }) {
                            Text(allowUnlimited ? "全部不限" : "全量 \(maxCount)")
                                .font(.system(size: 12.5, weight: isFull ? .bold : .medium))
                                .foregroundColor(isFull ? .white : .primary)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 8)
                                .background(isFull ? AppTheme.tealPrimary : AppTheme.subtleFill)
                                .cornerRadius(9)
                        }
                        .buttonStyle(.plain)
                    }

                    // Big readout + stepper
                    HStack {
                        Button(action: { draft = max(draft - step, effectiveMin) }) {
                            Image(systemName: "minus.circle.fill")
                                .font(.system(size: 28))
                                .foregroundColor(draft > effectiveMin ? AppTheme.tealPrimary : .secondary.opacity(0.4))
                        }
                        .disabled(draft <= effectiveMin)
                        .buttonStyle(.plain)

                        Spacer()

                        VStack(spacing: 2) {
                            Text(allowUnlimited && isFull ? "全部不限" : "\(draft) 题")
                                .font(.system(size: 26, weight: .bold))
                                .foregroundColor(AppTheme.tealPrimary)
                            Text("可选范围 \(effectiveMin) ~ \(maxCount) 题")
                                .font(.system(size: 11.5))
                                .foregroundColor(.secondary)
                        }

                        Spacer()

                        Button(action: { draft = min(draft + step, maxCount) }) {
                            Image(systemName: "plus.circle.fill")
                                .font(.system(size: 28))
                                .foregroundColor(draft < maxCount ? AppTheme.tealPrimary : .secondary.opacity(0.4))
                        }
                        .disabled(draft >= maxCount)
                        .buttonStyle(.plain)
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 12)
                    .background(AppTheme.cardBackground)
                    .cornerRadius(14)

                    if maxCount > effectiveMin {
                        Slider(
                            value: Binding(
                                get: { Double(draft) },
                                set: { raw in
                                    if step > 1 && raw < Double(maxCount) - 2 {
                                        let snapped = Int((raw / Double(step)).rounded()) * step
                                        draft = min(max(snapped, effectiveMin), maxCount)
                                    } else {
                                        draft = min(max(Int(raw.rounded()), effectiveMin), maxCount)
                                    }
                                }
                            ),
                            in: Double(effectiveMin)...Double(maxCount)
                        )
                        .accentColor(AppTheme.tealPrimary)
                    }

                    if let bd = breakdown, draft > 0 {
                        VStack(spacing: 8) {
                            GeometryReader { geo in
                                let w = max(geo.size.width, 1)
                                let total = max(Double(bd[0] + bd[1] + bd[2]), 1)
                                HStack(spacing: 0) {
                                    if bd[0] > 0 {
                                        Rectangle().fill(AppTheme.publicBadge).frame(width: w * Double(bd[0]) / total)
                                    }
                                    if bd[1] > 0 {
                                        Rectangle().fill(AppTheme.basicBadge).frame(width: w * Double(bd[1]) / total)
                                    }
                                    if bd[2] > 0 {
                                        Rectangle().fill(AppTheme.lawBadge).frame(width: w * Double(bd[2]) / total)
                                    }
                                }
                                .background(AppTheme.subtleFill)
                                .cornerRadius(4)
                            }
                            .frame(height: 8)

                            HStack {
                                legend(AppTheme.publicBadge, "图片 \(bd[0])题")
                                Spacer()
                                legend(AppTheme.basicBadge, "基础 \(bd[1])题")
                                Spacer()
                                legend(AppTheme.lawBadge, "法规 \(bd[2])题")
                            }
                        }
                        .padding(12)
                        .background(AppTheme.cardBackground)
                        .cornerRadius(12)
                    }

                    if let resetVal = defaultResetCount {
                        let target = (allowUnlimited && resetVal <= 0) ? maxCount : min(max(resetVal, effectiveMin), maxCount)
                        if draft != target {
                            Button(action: { draft = target }) {
                                HStack {
                                    Image(systemName: "arrow.counterclockwise")
                                    Text(allowUnlimited && resetVal <= 0 ? "恢复全部不限" : "恢复默认 \(target) 题")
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
                }
                .padding(16)
            }
            .background(AppTheme.pageBackground.ignoresSafeArea())
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button("取消") { dismiss() }
                }
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button(confirmLabel) {
                        let result = (allowUnlimited && draft >= maxCount) ? 0 : draft
                        onConfirm(result)
                        dismiss()
                    }
                    .font(.system(size: 16, weight: .bold))
                }
            }
        }
        .navigationViewStyle(.stack)
    }

    private func legend(_ color: Color, _ label: String) -> some View {
        HStack(spacing: 4) {
            Circle().fill(color).frame(width: 8, height: 8)
            Text(label).font(.system(size: 12, weight: .medium)).foregroundColor(.secondary)
        }
    }
}
