import Foundation

final class ProgressStore {
    private let fileURL: URL

    init() {
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        let folder = dir.appendingPathComponent("RadiationSafetyQuiz", isDirectory: true)
        try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        self.fileURL = folder.appendingPathComponent("user_progress_v1.json")
    }

    func load() -> UserProgress {
        guard let data = try? Data(contentsOf: fileURL),
              let decoded = try? JSONDecoder().decode(UserProgress.self, from: data) else {
            return UserProgress()
        }
        return decoded
    }

    func save(_ progress: UserProgress) {
        guard let data = try? JSONEncoder().encode(progress) else { return }
        try? data.write(to: fileURL, options: .atomic)
    }

    func clearAll() {
        try? FileManager.default.removeItem(at: fileURL)
    }
}
