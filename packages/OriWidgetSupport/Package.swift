// swift-tools-version: 6.2

// Собирает общий контракт снимка для приложений Ori и их виджетов.

import PackageDescription

let package = Package(
    name: "OriWidgetSupport",
    platforms: [.macOS(.v26), .iOS(.v26)],
    products: [.library(name: "OriWidgetSupport", targets: ["OriWidgetSupport"])],
    dependencies: [.package(path: "../OriDomain")],
    targets: [
        .target(name: "OriWidgetSupport", dependencies: ["OriDomain"], exclude: ["README.md"]),
        .testTarget(name: "OriWidgetSupportTests", dependencies: ["OriWidgetSupport"],
                    exclude: ["README.md"]),
    ]
)
