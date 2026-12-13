import SwiftUI

@main
struct RadiationSafetyQuizApp: App {
    @StateObject private var viewModel = QuizViewModel()

    var body: some Scene {
        WindowGroup {
            RootView(vm: viewModel)
                .preferredColorScheme(viewModel.progress.themeMode.colorScheme)
        }
    }
}
