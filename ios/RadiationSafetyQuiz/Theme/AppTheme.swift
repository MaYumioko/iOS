import SwiftUI

enum AppTheme {
    static let tealPrimary = Color(hex: 0x0E6B7E)
    static let tealPrimaryDark = Color(hex: 0x084B5A)
    static let tealCyanAccent = Color(hex: 0x0E7490)
    static let amberAccent = Color(hex: 0xD97706)
    static let correctGreen = Color(hex: 0x15803D)
    static let correctGreenBg = Color(hex: 0xDCFCE7)
    static let wrongRed = Color(hex: 0xDC2626)
    static let wrongRedBg = Color(hex: 0xFEE2E2)
    static let partialAmber = Color(hex: 0xB45309)
    static let partialAmberBg = Color(hex: 0xFEF3C7)

    static let publicBadge = Color(hex: 0xD97706)
    static let basicBadge = Color(hex: 0x0E6B7E)
    static let lawBadge = Color(hex: 0x4F46E5)

    static let pageBackground = Color(UIColor.systemGroupedBackground)
    static let cardBackground = Color(UIColor.secondarySystemGroupedBackground)
    static let subtleFill = Color(UIColor.tertiarySystemFill)
    static let borderColor = Color(UIColor.separator).opacity(0.45)

    static func categoryColor(_ category: QuestionCategory) -> Color {
        switch category {
        case .publicImage: return publicBadge
        case .specBasic: return basicBadge
        case .specLaw: return lawBadge
        }
    }
}

extension Color {
    init(hex: UInt, alpha: Double = 1.0) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255.0,
            green: Double((hex >> 8) & 0xFF) / 255.0,
            blue: Double(hex & 0xFF) / 255.0,
            opacity: alpha
        )
    }
}

func formatDurationSeconds(_ totalSec: Int) -> String {
    let safe = max(0, totalSec)
    let h = safe / 3600
    let m = (safe % 3600) / 60
    let s = safe % 60
    if h > 0 {
        return String(format: "%d:%02d:%02d", h, m, s)
    } else {
        return String(format: "%02d:%02d", m, s)
    }
}
