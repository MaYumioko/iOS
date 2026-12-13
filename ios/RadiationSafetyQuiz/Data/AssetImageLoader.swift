import UIKit

final class AssetImageLoader {
    static let shared = AssetImageLoader()

    private let cache = NSCache<NSString, UIImage>()

    private init() {
        cache.countLimit = 120
    }

    func image(named fileName: String) -> UIImage? {
        let key = fileName as NSString
        if let cached = cache.object(forKey: key) {
            return cached
        }

        let candidates: [URL?] = [
            Bundle.main.resourceURL?.appendingPathComponent("images").appendingPathComponent(fileName),
            Bundle.main.resourceURL?.appendingPathComponent(fileName),
        ]

        for candidate in candidates {
            if let url = candidate, FileManager.default.fileExists(atPath: url.path),
               let img = UIImage(contentsOfFile: url.path) {
                cache.setObject(img, forKey: key)
                return img
            }
        }
        return nil
    }
}
