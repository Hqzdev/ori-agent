// swift-tools-version: 6.2

// Собирает Swift-клиент локального сервера и его проверки контракта поверх OriDomain.

import PackageDescription

let package = Package(
    name: "OriAPI",
    platforms: [.macOS(.v26), .iOS(.v26)],
    products: [.library(name: "OriAPI", targets: ["OriAPI"])],
    dependencies: [.package(path: "../OriDomain")],
    targets: [
        .target(name: "OriAPI", dependencies: ["OriDomain"], exclude: ["README.md"]),
        .testTarget(name: "OriAPITests", dependencies: ["OriAPI"], exclude: ["README.md"]),
    ]
)
