import SwiftUI

struct ExamResultView: View {
    @ObservedObject var vm: QuizViewModel

    var body: some View {
        NavigationView {
            Group {
                if let record = vm.latestExamRecord {
                    resultContent(record)
                } else {
                    VStack(spacing: 12) {
                        Text("暂无成绩记录")
                            .foregroundColor(.secondary)
                        Button("返回首页") { vm.showExamCover = false }
                    }
                }
            }
            .background(AppTheme.pageBackground.ignoresSafeArea())
            .navigationTitle("模拟考成绩单")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button("返回") { vm.showExamCover = false }
                }
            }
        }
        .navigationViewStyle(.stack)
    }

    private func resultContent(_ record: ExamRecord) -> some View {
        let gradientColors = record.passed
            ? [Color(hex: 0x0F5132), AppTheme.correctGreen, Color(hex: 0x16A34A)]
            : [Color(hex: 0x7F1D1D), AppTheme.wrongRed, Color(hex: 0xEA580C)]
        let wrongOrPartialCount = record.categoryBreakdown.reduce(0) { $0 + $1.wrongCount + $1.partialCount }

        return ScrollView {
            VStack(spacing: 14) {
                // Hero Score Banner
                VStack(spacing: 10) {
                    HStack(spacing: 5) {
                        Image(systemName: record.passed ? "checkmark.circle.fill" : "exclamationmark.circle.fill")
                            .foregroundColor(.white)
                        Text(record.passed ? "考核合格（≥ \(record.passScore) 分）" : "暂未及格（及格线 \(record.passScore) 分）")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundColor(.white)
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 5)
                    .background(Color.white.opacity(0.2))
                    .cornerRadius(20)

                    HStack(alignment: .firstTextBaseline, spacing: 4) {
                        Text("\(record.earnedScore)")
                            .font(.system(size: 52, weight: .heavy))
                            .foregroundColor(.white)
                        Text("/ \(record.maxScore) 分")
                            .font(.system(size: 18, weight: .semibold))
                            .foregroundColor(.white.opacity(0.85))
                    }

                    Text("\(record.title) · 用时 \(formatDurationSeconds(record.durationSeconds))")
                        .font(.system(size: 13))
                        .foregroundColor(.white.opacity(0.9))
                }
                .frame(maxWidth: .infinity)
                .padding(20)
                .background(
                    LinearGradient(colors: gradientColors, startPoint: .topLeading, endPoint: .bottomTrailing)
                )
                .cornerRadius(22)

                // Type breakdown cards
                HStack(spacing: 10) {
                    metricCard(
                        title: "单选题（2分/题）",
                        main: "\(record.singleCorrect) / \(record.singleTotal)",
                        sub: "得 \(record.singleCorrect * 2) / \(record.singleTotal * 2) 分"
                    )
                    metricCard(
                        title: "多选题（4分/题）",
                        main: "全对 \(record.multiFullCorrect) · 漏选 \(record.multiPartial)",
                        sub: "共 \(record.multiTotal) 题（满分 \(record.multiTotal * 4) 分）"
                    )
                }

                // Per-bank breakdown
                VStack(alignment: .leading, spacing: 12) {
                    Text("分模块得分分析")
                        .font(.system(size: 16, weight: .bold))

                    ForEach(record.categoryBreakdown) { catSum in
                        let cat = QuestionCategory.fromKey(catSum.categoryKey)
                        let accent = AppTheme.categoryColor(cat)
                        let ratio = catSum.maxPoints > 0 ? min(max(Double(catSum.earnedPoints) / Double(catSum.maxPoints), 0), 1) : 0

                        VStack(alignment: .leading, spacing: 5) {
                            HStack {
                                Text(cat.shortName)
                                    .font(.system(size: 14.5, weight: .semibold))
                                Spacer()
                                Text("\(catSum.earnedPoints) / \(catSum.maxPoints) 分")
                                    .font(.system(size: 14, weight: .bold))
                                    .foregroundColor(accent)
                            }
                            GeometryReader { geo in
                                ZStack(alignment: .leading) {
                                    Capsule().fill(accent.opacity(0.15))
                                    Capsule().fill(accent).frame(width: geo.size.width * ratio)
                                }
                            }
                            .frame(height: 7)

                            Text("共 \(catSum.totalQuestions) 题：全对 \(catSum.fullCorrectCount) · 少选 \(catSum.partialCount) · 错/漏 \(catSum.wrongCount)")
                                .font(.system(size: 12))
                                .foregroundColor(.secondary)
                        }
                    }
                }
                .padding(16)
                .background(AppTheme.cardBackground)
                .cornerRadius(16)
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(AppTheme.borderColor, lineWidth: 1))

                // Actions
                VStack(spacing: 10) {
                    if wrongOrPartialCount > 0 {
                        Button(action: { vm.openExamReview(record: record, onlyIncorrect: true) }) {
                            HStack(spacing: 6) {
                                Image(systemName: "exclamationmark.circle.fill")
                                Text("查看错题与漏选题解析（\(wrongOrPartialCount) 题）")
                                    .font(.system(size: 15, weight: .semibold))
                            }
                            .foregroundColor(.white)
                            .frame(maxWidth: .infinity)
                            .frame(height: 48)
                            .background(AppTheme.wrongRed)
                            .cornerRadius(12)
                        }
                        .buttonStyle(.plain)
                    }

                    Button(action: { vm.openExamReview(record: record, onlyIncorrect: false) }) {
                        HStack(spacing: 6) {
                            Image(systemName: "eye.fill")
                            Text("查看全部 \(record.totalQuestions) 题详细解析")
                                .font(.system(size: 15, weight: .semibold))
                        }
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity)
                        .frame(height: 48)
                        .background(AppTheme.tealPrimary)
                        .cornerRadius(12)
                    }
                    .buttonStyle(.plain)

                    Button(action: { vm.showExamCover = false }) {
                        HStack(spacing: 6) {
                            Image(systemName: "house.fill")
                            Text("返回")
                                .font(.system(size: 15, weight: .semibold))
                        }
                        .foregroundColor(AppTheme.tealPrimary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 46)
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(AppTheme.tealPrimary.opacity(0.5), lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                }

                Spacer(minLength: 16)
            }
            .padding(16)
        }
    }

    private func metricCard(title: String, main: String, sub: String) -> some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(title)
                .font(.system(size: 12))
                .foregroundColor(.secondary)
            Text(main)
                .font(.system(size: 15, weight: .bold))
                .lineLimit(1)
                .minimumScaleFactor(0.8)
            Text(sub)
                .font(.system(size: 12))
                .foregroundColor(AppTheme.tealPrimary)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(AppTheme.cardBackground)
        .cornerRadius(14)
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(AppTheme.borderColor, lineWidth: 1))
    }
}
