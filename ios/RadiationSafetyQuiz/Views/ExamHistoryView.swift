import SwiftUI

struct ExamHistoryView: View {
    @ObservedObject var vm: QuizViewModel

    private static let dateFormatter: DateFormatter = {
        let df = DateFormatter()
        df.locale = Locale(identifier: "zh_CN")
        df.dateFormat = "yyyy-MM-dd HH:mm"
        return df
    }()

    var body: some View {
        let records = vm.progress.examHistory

        Group {
            if records.isEmpty {
                VStack {
                    Spacer()
                    Text("暂无模拟考试记录，快去完成首套模拟考吧")
                        .foregroundColor(.secondary)
                    Spacer()
                }
                .frame(maxWidth: .infinity)
            } else {
                ScrollView {
                    LazyVStack(spacing: 12) {
                        ForEach(records) { rec in
                            let dateStr = Self.dateFormatter.string(from: Date(timeIntervalSince1970: Double(rec.timestampMillis) / 1000.0))

                            HStack(spacing: 10) {
                                VStack(alignment: .leading, spacing: 4) {
                                    HStack(spacing: 8) {
                                        Text("\(rec.earnedScore) / \(rec.maxScore) 分")
                                            .font(.system(size: 20, weight: .heavy))
                                            .foregroundColor(rec.passed ? AppTheme.correctGreen : AppTheme.wrongRed)

                                        Text(rec.passed ? "合格" : "未及格")
                                            .font(.system(size: 11.5, weight: .bold))
                                            .foregroundColor(rec.passed ? AppTheme.correctGreen : AppTheme.wrongRed)
                                            .padding(.horizontal, 7)
                                            .padding(.vertical, 2)
                                            .background(rec.passed ? AppTheme.correctGreenBg : AppTheme.wrongRedBg)
                                            .cornerRadius(6)
                                    }

                                    Text(rec.title)
                                        .font(.system(size: 14, weight: .semibold))
                                        .foregroundColor(.primary)

                                    Text("\(dateStr) · 用时 \(formatDurationSeconds(rec.durationSeconds)) · 单选对 \(rec.singleCorrect)/\(rec.singleTotal) · 多选全对 \(rec.multiFullCorrect)/\(rec.multiTotal)")
                                        .font(.system(size: 12))
                                        .foregroundColor(.secondary)
                                }
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .contentShape(Rectangle())
                                .onTapGesture {
                                    vm.openExamRecordResult(rec)
                                }

                                Button(action: { vm.deleteExamRecord(rec.id) }) {
                                    Image(systemName: "trash")
                                        .foregroundColor(.secondary)
                                        .frame(width: 36, height: 36)
                                }
                                .buttonStyle(.plain)
                            }
                            .padding(14)
                            .background(AppTheme.cardBackground)
                            .cornerRadius(16)
                            .overlay(RoundedRectangle(cornerRadius: 16).stroke(AppTheme.borderColor, lineWidth: 1))
                        }
                    }
                    .padding(16)
                }
            }
        }
        .background(AppTheme.pageBackground.ignoresSafeArea())
        .navigationTitle("模拟考试记录（\(records.count)）")
        .navigationBarTitleDisplayMode(.inline)
    }
}
