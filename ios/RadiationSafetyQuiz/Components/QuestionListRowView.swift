import SwiftUI

struct QuestionListRowView: View {
    let question: Question
    var badgeText: String? = nil
    var badgeColor: Color = AppTheme.publicBadge
    var badgeBg: Color = AppTheme.publicBadge.opacity(0.14)
    var showKeyTipPreview: Bool = true
    let onTap: () -> Void
    var trailingIcon: String? = nil
    var onTrailingTap: (() -> Void)? = nil

    var body: some View {
        HStack(alignment: .center, spacing: 8) {
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 6) {
                    Text("\(question.questionCategory.shortName) #\(question.number)")
                        .font(.system(size: 11, weight: .semibold))
                        .foregroundColor(AppTheme.tealPrimary)
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .background(AppTheme.tealPrimary.opacity(0.13))
                        .cornerRadius(5)

                    Text(question.isMulti ? "多选" : "单选")
                        .font(.system(size: 11, weight: .medium))
                        .foregroundColor(.secondary)
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .background(AppTheme.subtleFill)
                        .cornerRadius(5)

                    if question.hasAnyImage {
                        Image(systemName: "photo")
                            .font(.system(size: 12))
                            .foregroundColor(AppTheme.publicBadge)
                    }

                    if let badge = badgeText, !badge.isEmpty {
                        Text(badge)
                            .font(.system(size: 11, weight: .semibold))
                            .foregroundColor(badgeColor)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .background(badgeBg)
                            .cornerRadius(5)
                    }
                }

                Text(question.stem)
                    .font(.system(size: 14))
                    .foregroundColor(.primary)
                    .lineLimit(2)
                    .multilineTextAlignment(.leading)

                if !question.topic.isEmpty {
                    HStack(spacing: 4) {
                        Image(systemName: "tag.fill")
                            .font(.system(size: 10))
                            .foregroundColor(AppTheme.lawBadge)
                        Text(question.topic)
                            .font(.system(size: 11, weight: .medium))
                            .foregroundColor(AppTheme.lawBadge)
                            .lineLimit(1)
                    }
                    .padding(.horizontal, 7)
                    .padding(.vertical, 2)
                    .background(AppTheme.lawBadge.opacity(0.12))
                    .cornerRadius(6)
                }

                if showKeyTipPreview && !question.keyTip.isEmpty {
                    HStack(spacing: 4) {
                        Image(systemName: "lightbulb.fill")
                            .font(.system(size: 11))
                            .foregroundColor(AppTheme.amberAccent)
                        Text(question.keyTip)
                            .font(.system(size: 11.5))
                            .foregroundColor(.secondary)
                            .lineLimit(1)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
            .onTapGesture(perform: onTap)

            if let iconName = trailingIcon, let action = onTrailingTap {
                Button(action: action) {
                    Image(systemName: iconName)
                        .font(.system(size: 17))
                        .foregroundColor(.secondary)
                        .frame(width: 36, height: 36)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(12)
        .background(AppTheme.cardBackground)
        .cornerRadius(14)
        .overlay(
            RoundedRectangle(cornerRadius: 14)
                .stroke(AppTheme.borderColor, lineWidth: 1)
        )
    }
}
