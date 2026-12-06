// Помогает восстановить состояние системного вызова после прерывания.

import OriDomain
import Foundation

public struct AppleUncertainAction: Identifiable, Sendable {
    public let invocation: OriV3.ToolInvocation
    public let preparation: OriV3.PreparedAction
    public var id: UUID { invocation.metadata.id }
}

public enum AppleInvocationRecovery {
    // Определяет результат `pending` по `plugin`, `deviceID`.
    public static func pending(plugin: ApplePluginID, deviceID: UUID, actions: [OriV3.PreparedAction], invocations: [OriV3.ToolInvocation]) -> [AppleUncertainAction] {
        let prefix = "apple_" + plugin.rawValue.dropFirst(6) + "_"
        return invocations.compactMap { invocation in
            guard invocation.state == .unknown, invocation.execution.executorDeviceId == deviceID,
                  let action = actions.first(where: { $0.metadata.id == invocation.preparedActionId && $0.toolId.hasPrefix(prefix) }) else { return nil }
            return .init(invocation: invocation, preparation: action)
        }
    }
}
