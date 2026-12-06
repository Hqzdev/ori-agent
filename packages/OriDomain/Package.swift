// swift-tools-version: 6.2

// Собирает общие доменные модели без зависимости от интерфейса или хранилища.

import PackageDescription

let package = Package(
    name: "OriDomain",
    platforms: [.macOS(.v26), .iOS(.v26)],
    products: [.library(name: "OriDomain", targets: ["OriDomain"])],
    dependencies: [],
    targets: [
        .target(name: "OriDomain", dependencies: [], exclude: ["README.md", "V3/README.md"]),
        .testTarget(name: "OriDomainTests", dependencies: ["OriDomain"], exclude: ["README.md"]),
    ]
)
