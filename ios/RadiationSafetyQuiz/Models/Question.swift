import Foundation
import SwiftUI

struct QuestionBankPayload: Codable {
    var version: String = "2022.01"
    var generatedAt: String = ""
    var stats: BankStats = BankStats()
    var questions: [Question] = []

    enum CodingKeys: String, CodingKey {
        case version, generatedAt, stats, questions
    }

    init(
        version: String = "2022.01",
        generatedAt: String = "",
        stats: BankStats = BankStats(),
        questions: [Question] = []
    ) {
        self.version = version
        self.generatedAt = generatedAt
        self.stats = stats
        self.questions = questions
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        version = try c.decodeIfPresent(String.self, forKey: .version) ?? "2022.01"
        generatedAt = try c.decodeIfPresent(String.self, forKey: .generatedAt) ?? ""
        stats = try c.decodeIfPresent(BankStats.self, forKey: .stats) ?? BankStats()
        questions = try c.decodeIfPresent([Question].self, forKey: .questions) ?? []
    }
}

struct BankStats: Codable {
    var total: Int = 0
    var publicImage: Int = 0
    var specBasic: Int = 0
    var specLaw: Int = 0
    var uniqueImages: Int = 0

    enum CodingKeys: String, CodingKey {
        case total, publicImage, specBasic, specLaw, uniqueImages
    }

    init(total: Int = 0, publicImage: Int = 0, specBasic: Int = 0, specLaw: Int = 0, uniqueImages: Int = 0) {
        self.total = total
        self.publicImage = publicImage
        self.specBasic = specBasic
        self.specLaw = specLaw
        self.uniqueImages = uniqueImages
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        total = try c.decodeIfPresent(Int.self, forKey: .total) ?? 0
        publicImage = try c.decodeIfPresent(Int.self, forKey: .publicImage) ?? 0
        specBasic = try c.decodeIfPresent(Int.self, forKey: .specBasic) ?? 0
        specLaw = try c.decodeIfPresent(Int.self, forKey: .specLaw) ?? 0
        uniqueImages = try c.decodeIfPresent(Int.self, forKey: .uniqueImages) ?? 0
    }
}

struct Question: Codable, Identifiable, Equatable {
    let id: String
    let number: Int
    let bank: String
    let category: String
    let type: String
    let stem: String
    let stemImages: [String]
    let options: [QuestionOption]
    let answer: [String]
    let topic: String
    let explanation: String
    let keyTip: String
    let reference: String

    enum CodingKeys: String, CodingKey {
        case id, number, bank, category, type, stem, stemImages, options, answer
        case topic, explanation, keyTip, reference
    }

    init(
        id: String,
        number: Int,
        bank: String,
        category: String,
        type: String,
        stem: String,
        stemImages: [String] = [],
        options: [QuestionOption] = [],
        answer: [String] = [],
        topic: String = "",
        explanation: String = "",
        keyTip: String = "",
        reference: String = ""
    ) {
        self.id = id
        self.number = number
        self.bank = bank
        self.category = category
        self.type = type
        self.stem = stem
        self.stemImages = stemImages
        self.options = options
        self.answer = answer
        self.topic = topic
        self.explanation = explanation
        self.keyTip = keyTip
        self.reference = reference
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        number = try c.decode(Int.self, forKey: .number)
        bank = try c.decode(String.self, forKey: .bank)
        category = try c.decode(String.self, forKey: .category)
        type = try c.decode(String.self, forKey: .type)
        stem = try c.decode(String.self, forKey: .stem)
        stemImages = try c.decodeIfPresent([String].self, forKey: .stemImages) ?? []
        options = try c.decodeIfPresent([QuestionOption].self, forKey: .options) ?? []
        answer = try c.decodeIfPresent([String].self, forKey: .answer) ?? []
        topic = try c.decodeIfPresent(String.self, forKey: .topic) ?? ""
        explanation = try c.decodeIfPresent(String.self, forKey: .explanation) ?? ""
        keyTip = try c.decodeIfPresent(String.self, forKey: .keyTip) ?? ""
        reference = try c.decodeIfPresent(String.self, forKey: .reference) ?? ""
    }

    var questionCategory: QuestionCategory {
        QuestionCategory.fromKey(category)
    }

    var isMulti: Bool { type == "multi" }
    var isSingle: Bool { type == "single" }
    var maxPoints: Int { isMulti ? 4 : 2 }

    var hasAnyImage: Bool {
        !stemImages.isEmpty || options.contains { !($0.image ?? "").isEmpty }
    }

    var hasOptionImages: Bool {
        options.contains { !($0.image ?? "").isEmpty }
    }

    var hasExplanation: Bool {
        !explanation.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ||
        !keyTip.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ||
        !topic.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var answerSet: Set<String> { Set(answer) }

    var formattedAnswer: String { answer.joined(separator: "、") }
}

struct QuestionOption: Codable, Equatable, Identifiable {
    let label: String
    let text: String
    let image: String?

    var id: String { label }

    enum CodingKeys: String, CodingKey {
        case label, text, image
    }

    init(label: String, text: String = "", image: String? = nil) {
        self.label = label
        self.text = text
        self.image = image
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        label = try c.decode(String.self, forKey: .label)
        text = try c.decodeIfPresent(String.self, forKey: .text) ?? ""
        image = try c.decodeIfPresent(String.self, forKey: .image)
    }
}

struct DisplayedOption: Equatable, Identifiable {
    let displayLabel: String
    let originalLabel: String
    let text: String
    let image: String?

    var id: String { originalLabel }
}

struct ResolvedQuestionOptions: Equatable {
    let options: [DisplayedOption]
    let isShuffled: Bool
    let originalToDisplay: [String: String]
    let displayToOriginal: [String: String]

    func formatLabelsForDisplay<C: Collection>(_ originalLabels: C) -> String where C.Element == String {
        let mapped = Set(originalLabels.map { originalToDisplay[$0] ?? $0 })
        return mapped.sorted().joined(separator: "、")
    }

    func mappingSummary() -> String {
        options.map { "\($0.displayLabel)=原\($0.originalLabel)" }.joined(separator: " · ")
    }
}

enum QuestionCategory: String, CaseIterable, Identifiable, Codable {
    case publicImage = "public_image"
    case specBasic = "spec_basic"
    case specLaw = "spec_law"

    var id: String { rawValue }
    var key: String { rawValue }

    var displayName: String {
        switch self {
        case .publicImage: return "公共题库 · 图片类试题"
        case .specBasic: return "科研生产 · 辐射防护基础"
        case .specLaw: return "科研生产 · 辐射安全法规"
        }
    }

    var shortName: String {
        switch self {
        case .publicImage: return "公共图片题"
        case .specBasic: return "专业基础"
        case .specLaw: return "法律法规"
        }
    }

    var weightDescription: String {
        switch self {
        case .publicImage: return "考卷占比 30%"
        case .specBasic: return "专业占比 60%（总卷 42%）"
        case .specLaw: return "专业占比 40%（总卷 28%）"
        }
    }

    static func fromKey(_ key: String) -> QuestionCategory {
        QuestionCategory(rawValue: key) ?? .specBasic
    }
}

enum TypeFilter: String, CaseIterable, Identifiable {
    case all
    case single
    case multi

    var id: String { rawValue }

    var label: String {
        switch self {
        case .all: return "全部题型"
        case .single: return "仅单选"
        case .multi: return "仅多选"
        }
    }
}

enum TopicDomain: String, CaseIterable, Identifiable {
    case physics
    case protection
    case law

    var id: String { rawValue }

    var label: String {
        switch self {
        case .physics: return "物理基础与生物效应"
        case .protection: return "辐射防护与监测技术"
        case .law: return "法律法规与事故应急"
        }
    }

    var shortLabel: String {
        switch self {
        case .physics: return "物理与效应"
        case .protection: return "防护与监测"
        case .law: return "法规与应急"
        }
    }

    var accent: Color {
        switch self {
        case .physics: return AppTheme.basicBadge
        case .protection: return AppTheme.publicBadge
        case .law: return AppTheme.lawBadge
        }
    }
}

struct StandardTopicMeta: Identifiable, Equatable {
    let order: Int
    let name: String
    let domain: TopicDomain
    var id: String { name }
}

let standardKnowledgeTopics: [StandardTopicMeta] = [
    StandardTopicMeta(order: 1, name: "原子结构与核素", domain: .physics),
    StandardTopicMeta(order: 2, name: "电离与非电离辐射", domain: .physics),
    StandardTopicMeta(order: 3, name: "射线性质与相互作用", domain: .physics),
    StandardTopicMeta(order: 4, name: "放射性衰变与半衰期", domain: .physics),
    StandardTopicMeta(order: 5, name: "天然与人工辐射源", domain: .physics),
    StandardTopicMeta(order: 6, name: "辐射量与单位", domain: .physics),
    StandardTopicMeta(order: 7, name: "生物效应与辐射敏感性", domain: .physics),
    StandardTopicMeta(order: 8, name: "辐射防护基本原则", domain: .protection),
    StandardTopicMeta(order: 9, name: "剂量限值与工作场所分区", domain: .protection),
    StandardTopicMeta(order: 10, name: "外照射防护与屏蔽", domain: .protection),
    StandardTopicMeta(order: 11, name: "内照射防护与废物管理", domain: .protection),
    StandardTopicMeta(order: 12, name: "辐射探测器原理与分类", domain: .protection),
    StandardTopicMeta(order: 13, name: "仪器性能与监测仪表读数", domain: .protection),
    StandardTopicMeta(order: 14, name: "场所、环境与流出物监测", domain: .protection),
    StandardTopicMeta(order: 15, name: "个人剂量监测与管理", domain: .protection),
    StandardTopicMeta(order: 16, name: "法规体系与监管职责", domain: .law),
    StandardTopicMeta(order: 17, name: "放射源与射线装置分类", domain: .law),
    StandardTopicMeta(order: 18, name: "辐射安全许可证与环评", domain: .law),
    StandardTopicMeta(order: 19, name: "豁免管理与进出口转让", domain: .law),
    StandardTopicMeta(order: 20, name: "辐射安全保卫与操作规范", domain: .law),
    StandardTopicMeta(order: 21, name: "辐射事故分级与应急响应", domain: .law),
]
