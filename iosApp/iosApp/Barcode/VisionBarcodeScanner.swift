import SharedLogic
import UIKit
import VisionKit

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// The system scanner owns the camera, the highlight, and the pinch zoom.

final class VisionBarcodeScanner: NSObject, BarcodeScanner, DataScannerViewControllerDelegate {
    private var continuation: CheckedContinuation<String, Error>?
    private var scanner: DataScannerViewController?

    func __scan() async throws -> String {
        try await withCheckedThrowingContinuation { continuation in
            Task { @MainActor in
                self.start(continuation)
            }
        }
    }

    @MainActor
    private func start(_ continuation: CheckedContinuation<String, Error>) {
        guard DataScannerViewController.isSupported, DataScannerViewController.isAvailable else {
            continuation.resume(returning: "")
            return
        }
        let view = DataScannerViewController(
            recognizedDataTypes: [.barcode()],
            qualityLevel: .balanced,
            recognizesMultipleItems: false,
            isHighFrameRateTrackingEnabled: false,
            isPinchToZoomEnabled: true,
            isGuidanceEnabled: true,
            isHighlightingEnabled: true,
        )
        view.delegate = self
        self.continuation = continuation
        self.scanner = view
        guard let presenter = topViewController() else {
            self.continuation = nil
            self.scanner = nil
            continuation.resume(returning: "")
            return
        }
        presenter.present(view, animated: true) {
            try? view.startScanning()
        }
        view.presentationController?.delegate = self
    }

    func dataScanner(
        _ dataScanner: DataScannerViewController,
        didAdd addedItems: [RecognizedItem],
        allItems: [RecognizedItem],
    ) {
        let code = addedItems.compactMap { item -> String? in
            guard case .barcode(let barcode) = item else {
                return nil
            }
            return barcode.payloadStringValue
        }.first { value in
            !value.isEmpty
        }
        guard let code else {
            return
        }
        finish(code, scanner: dataScanner)
    }

    func dataScanner(
        _ dataScanner: DataScannerViewController,
        becameUnavailableWithError error: DataScannerViewController.ScanningUnavailable,
    ) {
        finish("", scanner: dataScanner)
    }

    private func finish(_ code: String, scanner: DataScannerViewController) {
        guard let continuation else {
            return
        }
        self.continuation = nil
        scanner.stopScanning()
        scanner.dismiss(animated: true) {
            continuation.resume(returning: code)
        }
    }

    @MainActor
    private func topViewController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }
        var top = scene?.windows.first { $0.isKeyWindow }?.rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}

extension VisionBarcodeScanner: UIAdaptivePresentationControllerDelegate {
    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) {
        guard let scanner else {
            return
        }
        finish("", scanner: scanner)
    }
}
