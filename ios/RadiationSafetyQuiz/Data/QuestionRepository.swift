import Foundation

final class QuestionRepository {
    private var cachedPayload: QuestionBankPayload?
    private var indexById: [String: Question] = [:]

    func loadQuestions(from bundle: Bundle = .main) throws -> QuestionBankPayload {
        if let cached = cachedPayload {
            return cached
        }
        let url = bundle.url(forResource: "questions", withExtension: "json")
            ?? bundle.url(forResource: "questions", withExtension: "json", subdirectory: "data")

        guard let fileURL = url else {
            throw NSError(
                domain: "QuestionRepository",
                code: 404,
                userInfo: [NSLocalizedDescriptionKey: "未在安装包中找到题库文件 questions.json"]
            )
        }

        let data = try Data(contentsOf: fileURL)
        let payload = try JSONDecoder().decode(QuestionBankPayload.self, from: data)
        cachedPayload = payload
        indexById = Dictionary(uniqueKeysWithValues: payload.questions.map { ($0.id, $0) })
        return payload
    }

    func getAllQuestions() -> [Question] {
        cachedPayload?.questions ?? []
    }

    func getQuestionsByIds(_ ids: [String]) -> [Question] {
        ids.compactMap { indexById[$0] }
    }

    func getByCategory(_ category: QuestionCategory) -> [Question] {
        getAllQuestions().filter { $0.category == category.key }
    }

    func search(query: String, categoryFilter: QuestionCategory? = nil) -> [Question] {
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        let base = categoryFilter != nil ? getByCategory(categoryFilter!) : getAllQuestions()
        if trimmed.isEmpty {
            return Array(base.prefix(80))
        }
        let keywords = trimmed
            .components(separatedBy: .whitespacesAndNewlines)
            .filter { !$0.isEmpty }
            .map { $0.lowercased() }

        return base.filter { q in
            var parts: [String] = [String(q.number), q.topic, q.stem]
            for opt in q.options {
                if !opt.text.isEmpty { parts.append(opt.text) }
            }
            if !q.explanation.isEmpty { parts.append(q.explanation) }
            if !q.keyTip.isEmpty { parts.append(q.keyTip) }
            if !q.reference.isEmpty { parts.append(q.reference) }
            let searchable = parts.joined(separator: " ").lowercased()
            return keywords.allSatisfy { searchable.contains($0) }
        }
    }
}
