import SwiftUI

struct RootView: View {
    @ObservedObject var vm: QuizViewModel

    var body: some View {
        Group {
            if !vm.isLoaded {
                VStack(spacing: 14) {
                    ProgressView()
                        .scaleEffect(1.2)
                    Text("正在加载 623 道辐射安全试题...")
                        .font(.system(size: 15))
                        .foregroundColor(.secondary)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(AppTheme.pageBackground.ignoresSafeArea())
            } else if let err = vm.loadError {
                VStack(spacing: 12) {
                    Image(systemName: "exclamationmark.triangle.fill")
                        .font(.system(size: 36))
                        .foregroundColor(AppTheme.wrongRed)
                    Text("题库加载异常：\(err)")
                        .font(.system(size: 15))
                        .foregroundColor(AppTheme.wrongRed)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 24)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(AppTheme.pageBackground.ignoresSafeArea())
            } else {
                NavigationView {
                    HomeView(vm: vm)
                }
                .navigationViewStyle(.stack)
                .accentColor(AppTheme.tealPrimary)
                .fullScreenCover(isPresented: $vm.showPracticeCover) {
                    PracticeView(vm: vm)
                        .preferredColorScheme(vm.progress.themeMode.colorScheme)
                }
                .fullScreenCover(isPresented: $vm.showExamCover) {
                    ExamFlowView(vm: vm)
                        .preferredColorScheme(vm.progress.themeMode.colorScheme)
                }
            }
        }
    }
}
