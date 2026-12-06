// Проверяет, что состояние сценария сопряжения меняется вместе с результатом обмена.

import OriWorkspace
import CoreImage
import SwiftUI
import UIKit
import XCTest

@MainActor
final class WorkspaceDevicePairingTests: XCTestCase {
    // Проверяет ожидаемое поведение в сценарии
    // `testQRThenComputerCodePairsBothAuthoritiesWithoutManualPackets`.
    func testQRThenComputerCodePairsBothAuthoritiesWithoutManualPackets() async throws {
        let fixture = try await NearbyPairingFixture()
        try await fixture.connect()
        XCTAssertEqual(fixture.mac.displayCode.count, 6)
        XCTAssertTrue(fixture.phone.displayCode.isEmpty, "The phone asks for the computer's code")
        fixture.phone.code = fixture.mac.displayCode
        fixture.phone.confirm()
        try await wait { fixture.mac.phase == .complete && fixture.phone.phase == .complete }
        let macPeers = try await fixture.macAuthority.devices()
        let phonePeers = try await fixture.phoneAuthority.devices()
        XCTAssertEqual(macPeers.map(\.id), [fixture.phoneID.deviceID])
        XCTAssertEqual(phonePeers.map(\.id), [fixture.macID.deviceID])
        try await fixture.close()
    }

    // Проверяет, что реализация исключает повтор или нежелательный эффект в сценарии
    // `testWrongCodeDoesNotSendConfirmationOrTrustEitherDevice`.
    func testWrongCodeDoesNotSendConfirmationOrTrustEitherDevice() async throws {
        let fixture = try await NearbyPairingFixture()
        try await fixture.connect()
        let count = fixture.phoneWire.sent.count
        fixture.phone.code = fixture.mac.displayCode == "000000" ? "111111" : "000000"
        fixture.phone.confirm()
        XCTAssertEqual(fixture.phone.failure, .wrongCode)
        XCTAssertEqual(fixture.phone.phase, .enteringCode)
        XCTAssertEqual(fixture.phoneWire.sent.count, count)
        let macPeers = try await fixture.macAuthority.devices()
        let phonePeers = try await fixture.phoneAuthority.devices()
        XCTAssertTrue(macPeers.isEmpty && phonePeers.isEmpty)
        fixture.phone.code = fixture.mac.displayCode
        fixture.phone.confirm()
        try await wait { fixture.mac.phase == .complete && fixture.phone.phase == .complete }
        try await fixture.close()
    }

    // Проверяет ожидаемое поведение в сценарии
    // `testActualQRCodeCanBeDecodedAndExpiredOrForeignCodesAreRejected`.
    func testActualQRCodeCanBeDecodedAndExpiredOrForeignCodesAreRejected() async throws {
        let fixture = try await NearbyPairingFixture()
        await fixture.mac.host(using: fixture.macCommands)
        XCTAssertLessThanOrEqual(fixture.mac.qrCode.utf8.count, 160)
        let bundle = Bundle(for: Self.self)
        XCTAssertNotNil(UIImage(named: "OriPairingMark", in: bundle, compatibleWith: nil))
        let renderer = ImageRenderer(content: WorkspacePairingQRCode(value: fixture.mac.qrCode, resourceBundle: bundle))
        renderer.scale = 2
        let image = try XCTUnwrap(renderer.cgImage)
        let detector = try XCTUnwrap(CIDetector(ofType: CIDetectorTypeQRCode, context: CIContext(),
            options: [CIDetectorAccuracy: CIDetectorAccuracyHigh]))
        let features = detector.features(in: CIImage(cgImage: image))
        let decoded = try XCTUnwrap((features.first as? CIQRCodeFeature)?.messageString)
        XCTAssertEqual(decoded, fixture.mac.qrCode)
        let link = try WorkspacePairingLink.decode(decoded)
        XCTAssertThrowsError(try WorkspacePairingLink.decode(decoded, now: link.expiresAt.addingTimeInterval(1)))
        XCTAssertThrowsError(try WorkspacePairingLink.decode("https://example.com"))
        await fixture.phone.join("not-a-ori-code", using: fixture.phoneCommands)
        XCTAssertEqual(fixture.phone.phase, .failed)
        XCTAssertEqual(fixture.phone.failure, .invalidQR)
        try await fixture.close()
    }

    // Проверяет, что реализация отклоняет неподходящие данные в сценарии
    // `testInvitationFingerprintRejectsSubstitutionBeforeSendingPhoneClaim`.
    func testInvitationFingerprintRejectsSubstitutionBeforeSendingPhoneClaim() async throws {
        let fixture = try await NearbyPairingFixture()
        await fixture.mac.host(using: fixture.macCommands)
        let otherInvitation = try await fixture.macCommands.createDeviceInvite()
        fixture.macWire.intercept = { message in
            if case .invitation = message { return .invitation(otherInvitation) }
            return message
        }
        await fixture.phone.join(fixture.mac.qrCode, using: fixture.phoneCommands)
        try await wait { fixture.phone.phase == .failed }
        XCTAssertEqual(fixture.phone.failure, .invalidQR)
        XCTAssertTrue(fixture.phoneWire.sent.isEmpty)
        let peers = try await fixture.phoneAuthority.devices()
        XCTAssertTrue(peers.isEmpty)
        try await fixture.close()
    }

    // Проверяет, что реализация отклоняет неподходящие данные в сценарии
    // `testCompactLinkRoundTripsAndRejectsTruncatedOrOldFormats`.
    func testCompactLinkRoundTripsAndRejectsTruncatedOrOldFormats() throws {
        let invitation = "blot-pair:" + String(repeating: "a", count: 900)
        let link = WorkspacePairingLink(invitation: invitation)
        XCTAssertLessThanOrEqual(link.encoded.utf8.count, 160)
        let decoded = try WorkspacePairingLink.decode(link.encoded)
        XCTAssertEqual(decoded, link)
        XCTAssertTrue(decoded.verifies(invitation))
        XCTAssertFalse(decoded.verifies(invitation + "changed"))
        XCTAssertThrowsError(try WorkspacePairingLink.decode(String(link.encoded.dropLast())))
        XCTAssertThrowsError(try WorkspacePairingLink.decode("blot-connect:old-format"))
    }

    // Проверяет ожидаемое поведение в сценарии
    // `testFiveWrongRemoteCodesStopAttemptWithoutGrantingTrust`.
    func testFiveWrongRemoteCodesStopAttemptWithoutGrantingTrust() async throws {
        let fixture = try await NearbyPairingFixture()
        try await fixture.connect()
        let wrong = fixture.mac.displayCode == "000000" ? "111111" : "000000"
        for _ in 0..<5 { fixture.macWire.onEvent?(.message(.confirm(wrong))) }
        try await wait { fixture.mac.phase == .failed }
        XCTAssertEqual(fixture.mac.failure, .tooManyAttempts)
        let peers = try await fixture.macAuthority.devices()
        XCTAssertTrue(peers.isEmpty)
        try await fixture.close()
    }

    // Проверяет квитанцию команды в сценарии
    // `testPrematureReceiptAndCallbacksFromOldAttemptCannotCompletePairing`.
    func testPrematureReceiptAndCallbacksFromOldAttemptCannotCompletePairing() async throws {
        let fixture = try await NearbyPairingFixture()
        await fixture.mac.host(using: fixture.macCommands)
        let oldEvent = fixture.macWire.onEvent
        fixture.macWire.onEvent?(.message(.received))
        await _Concurrency.Task.yield()
        XCTAssertEqual(fixture.mac.phase, .waitingForPhone)
        let oldQR = fixture.mac.qrCode
        await fixture.mac.host(using: fixture.macCommands)
        XCTAssertNotEqual(fixture.mac.qrCode, oldQR)
        oldEvent?(.failed)
        oldEvent?(.message(.received))
        for _ in 0..<10 { await _Concurrency.Task.yield() }
        XCTAssertEqual(fixture.mac.phase, .waitingForPhone)
        XCTAssertNil(fixture.mac.failure)
        try await fixture.close()
    }

    // Проверяет ожидаемое поведение в сценарии `testConnectionFailureCanRestartWithNewQR`.
    func testConnectionFailureCanRestartWithNewQR() async throws {
        let fixture = try await NearbyPairingFixture()
        try await fixture.connect()
        fixture.macWire.onEvent?(.failed)
        try await wait { fixture.mac.phase == .failed }
        XCTAssertEqual(fixture.mac.failure, .disconnected)
        await fixture.mac.host(using: fixture.macCommands)
        XCTAssertEqual(fixture.mac.phase, .waitingForPhone)
        XCTAssertTrue(fixture.mac.displayCode.isEmpty)
        XCTAssertNil(fixture.mac.failure)
        try await fixture.close()
    }

    // Дожидается условие.
    private func wait(_ condition: () -> Bool) async throws {
        let deadline = Date().addingTimeInterval(3)
        while !condition() && Date() < deadline { await _Concurrency.Task.yield() }
        XCTAssertTrue(condition())
        if !condition() { throw WorkspacePairingFailure.unavailable }
    }
}

private actor NearbyPairingCredentials: WorkspaceCredentialStore {
    private var values: [String: Data] = [:]
    // Читает сохранённые учётные данные по `name`.
    func read(_ name: String) -> Data? { values[name] }
    // Записывает значение.
    func write(_ value: Data, name: String) { values[name] = value }
    // Удаляет учётные данные по `name`.
    func remove(_ name: String) { values[name] = nil }
}

@MainActor
private final class NearbyPairingFixture {
    let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
    let macID: WorkspaceIdentity
    let phoneID: WorkspaceIdentity
    let macAuthority: WorkspaceDeviceAuthority
    let phoneAuthority: WorkspaceDeviceAuthority
    let macCommands: LocalWorkspaceService
    let phoneCommands: LocalWorkspaceService
    let macWire = InMemoryPairingTransport(), phoneWire = InMemoryPairingTransport()
    let mac: WorkspaceDevicePairingSession
    let phone: WorkspaceDevicePairingSession

    // Создаёт `NearbyPairingFixture` и подготавливает его начальное состояние.
    init() async throws {
        let owner = UUID(), workspace = UUID()
        macID = .init(ownerID: owner, workspaceID: workspace, deviceID: UUID())
        phoneID = .init(ownerID: owner, workspaceID: workspace, deviceID: UUID())
        macAuthority = try await .open(identity: macID, credentials: NearbyPairingCredentials())
        phoneAuthority = try await .open(identity: phoneID, credentials: NearbyPairingCredentials())
        macCommands = try LocalWorkspaceService(databaseURL: directory.appendingPathComponent("mac/workspace.sqlite"),
            identity: macID, deviceAuthority: macAuthority)
        phoneCommands = try LocalWorkspaceService(databaseURL: directory.appendingPathComponent("phone/workspace.sqlite"),
            identity: phoneID, deviceAuthority: phoneAuthority)
        macWire.counterpart = phoneWire; phoneWire.counterpart = macWire
        mac = WorkspaceDevicePairingSession(transport: macWire)
        phone = WorkspaceDevicePairingSession(transport: phoneWire)
    }

    // Подключает результат операции `connect`.
    func connect() async throws {
        await mac.host(using: macCommands)
        await phone.join(mac.qrCode, using: phoneCommands)
        let deadline = Date().addingTimeInterval(3)
        while (mac.phase != .enteringCode || phone.phase != .enteringCode) && Date() < deadline {
            await _Concurrency.Task.yield()
        }
        XCTAssertEqual(mac.phase, .enteringCode)
        XCTAssertEqual(phone.phase, .enteringCode)
        if mac.phase != .enteringCode || phone.phase != .enteringCode { throw WorkspacePairingFailure.unavailable }
    }

    // Закрывает работу `NearbyPairingFixture`.
    func close() async throws {
        mac.stop(); phone.stop()
        try await macCommands.close(); try await phoneCommands.close()
        try FileManager.default.removeItem(at: directory)
    }
}

@MainActor
private final class InMemoryPairingTransport: WorkspacePairingTransport {
    var onEvent: ((WorkspacePairingTransportEvent) -> Void)?
    weak var counterpart: InMemoryPairingTransport?
    private var link: WorkspacePairingLink?
    private var connected = false
    private(set) var sent: [WorkspacePairingMessage] = []
    var intercept: ((WorkspacePairingMessage) -> WorkspacePairingMessage)?
    // Обрабатывает `host` с данными `link`.
    func host(_ link: WorkspacePairingLink) { self.link = link }
    // Объединяет ссылку.
    func join(_ link: WorkspacePairingLink) {
        guard counterpart?.link == link else { onEvent?(.failed); return }
        connected = true; counterpart?.connected = true
        counterpart?.onEvent?(.connected); onEvent?(.connected)
    }
    // Отправляет сообщение.
    func send(_ message: WorkspacePairingMessage) throws {
        guard connected else { throw WorkspacePairingFailure.disconnected }
        sent.append(message); counterpart?.onEvent?(.message(intercept?(message) ?? message))
    }
    // Останавливает транспорт.
    func stop() { connected = false; link = nil }
}
