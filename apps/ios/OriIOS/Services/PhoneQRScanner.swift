// Распознаёт QR-код камерой iPhone и передаёт приложению данные для сценария подключения.

import OriDesign
import SwiftUI
@preconcurrency import AVFoundation

struct PhoneQRScanner: UIViewControllerRepresentable {
    let onCode: (String) -> Void
    var cameraAccessMessage = "Camera access is unavailable. Paste the connection code instead."
    // Создаёт системное представление для встраивания в SwiftUI.
    func makeUIViewController(context: Context) -> CameraController {
        CameraController(onCode: onCode, cameraAccessMessage: cameraAccessMessage)
    }
    // Передаёт изменившееся состояние SwiftUI в уже созданное системное представление.
    func updateUIViewController(_ controller: CameraController, context: Context) { }

    @MainActor
    final class CameraController: UIViewController, @preconcurrency AVCaptureMetadataOutputObjectsDelegate {
        private let capture = AVCaptureSession()
        private let onCode: (String) -> Void
        private let cameraAccessMessage: String
        private let captureQueue = DispatchQueue(label: "dev.ori.qr-camera")
        private var preview: AVCaptureVideoPreviewLayer?
        private var delivered = false
        private var closed = false
        // Создаёт `CameraController` с указанными значениями `onCode`, `cameraAccessMessage`.
        init(onCode: @escaping (String) -> Void, cameraAccessMessage: String) {
            self.onCode = onCode; self.cameraAccessMessage = cameraAccessMessage
            super.init(nibName: nil, bundle: nil)
        }
        // Создаёт `CameraController` из `coder`.
        required init?(coder: NSCoder) { return nil }
        // Выполняет действие `viewDidLoad` в `CameraController`.
        override func viewDidLoad() {
            super.viewDidLoad(); view.backgroundColor = .black
            AVCaptureDevice.requestAccess(for: .video) { [weak self] allowed in
                Task { @MainActor [weak self] in
                    guard let self, !self.closed else { return }
                    if allowed { self.configure() } else { self.showError(self.cameraAccessMessage) }
                }
            }
        }
        // Настраивает результат операции `configure`.
        private func configure() {
            guard let device = AVCaptureDevice.default(for: .video), let input = try? AVCaptureDeviceInput(device: device), capture.canAddInput(input) else { showError("No camera is available."); return }
            capture.addInput(input)
            let output = AVCaptureMetadataOutput()
            guard capture.canAddOutput(output) else { showError("QR scanning is unavailable."); return }
            capture.addOutput(output); output.setMetadataObjectsDelegate(self, queue: .main); output.metadataObjectTypes = [.qr]
            let preview = AVCaptureVideoPreviewLayer(session: capture); preview.videoGravity = .resizeAspectFill; view.layer.addSublayer(preview); self.preview = preview
            let capture = capture
            captureQueue.async { capture.startRunning() }
        }
        // Выполняет действие `viewDidLayoutSubviews` в `CameraController`.
        override func viewDidLayoutSubviews() { super.viewDidLayoutSubviews(); preview?.frame = view.bounds }
        // Обрабатывает `viewWillDisappear` с данными `animated`.
        override func viewWillDisappear(_ animated: Bool) { super.viewWillDisappear(animated); closed = true; stopCapture() }
        // Обрабатывает `metadataOutput` с данными `output`, `objects`.
        func metadataOutput(_ output: AVCaptureMetadataOutput, didOutput objects: [AVMetadataObject], from connection: AVCaptureConnection) {
            guard !closed, !delivered, let object = objects.first as? AVMetadataMachineReadableCodeObject, let code = object.stringValue else { return }
            delivered = true; stopCapture(); onCode(code)
        }
        // Останавливает работу `CameraController`.
        private func stopCapture() {
            let capture = capture
            captureQueue.async { capture.stopRunning() }
        }
        // Показывает пояснение ошибки.
        private func showError(_ text: String) { let label = UILabel(frame: view.bounds); label.text = text; label.textColor = .white; label.numberOfLines = 0; label.textAlignment = .center; label.autoresizingMask = [.flexibleWidth, .flexibleHeight]; view.addSubview(label) }
    }
}
