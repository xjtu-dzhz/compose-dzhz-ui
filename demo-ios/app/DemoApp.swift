import DemoKit
import SwiftUI

@main
struct DemoApp: App {
    var body: some Scene {
        WindowGroup { DemoView().ignoresSafeArea() }
    }
}

private struct DemoView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController { Main_iosKt.MainViewController() }
    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
