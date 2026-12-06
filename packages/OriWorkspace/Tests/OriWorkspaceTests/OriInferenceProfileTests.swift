// Проверяет преобразование параметров модели в используемый профиль обращения к провайдеру.

import Foundation
import Testing
@testable import OriWorkspace

private actor InferenceProbe {
    var requests: [ChatModelRequest] = []
    // Записывает запрос.
    func record(_ request: ChatModelRequest) { requests.append(request) }
}

private struct InferenceProvider: OriSelectableModel {
    let probe: InferenceProbe
    var tier: OriModelTier = .mini

    // Определяет результат `selecting` по `tier`.
    func selecting(_ tier: OriModelTier) -> any ChatModel { Self(probe: probe, tier: tier) }
    // Возвращает поток данных по `request`.
    func stream(request: ChatModelRequest) -> AsyncThrowingStream<ChatModelEvent, Error> {
        AsyncThrowingStream { continuation in
            Task {
                await probe.record(request)
                continuation.yield(.text(tier.providerID))
                continuation.yield(.usage(try! ChatModelUsage(inputTokens: 20, outputTokens: 5)))
                continuation.yield(.finished(.stop))
                continuation.finish()
            }
        }
    }
}

// Проверяет ожидаемое поведение в сценарии `modelProfilesSelectProviderAndReviewBudget`.
@Test func modelProfilesSelectProviderAndReviewBudget() async throws {
    for tier in OriModelTier.allCases {
        for effort in OriModelEffort.allCases {
            let probe = InferenceProbe()
            let profile = OriInferenceProfile(tier: tier, effort: effort)
            let model = OriInferenceModel(provider: InferenceProvider(probe: probe), profile: profile)
            let tool = ChatToolDefinition(name: "lookup", description: "Search", parameters: .object([:]))
            let request = ChatModelRequest(messages: [.init(role: "user", content: "Compare A and B")],
                                           tools: [tool], maximumOutputTokens: 4096, requiredTool: tool.name)
            var text = ""
            var usage: ChatModelUsage?
            for try await event in model.stream(request: request) {
                if case .text(let part) = event { text += part }
                if case .usage(let total) = event { usage = total }
            }
            let calls = await probe.requests
            let budget = tier == .mini ? 0 : [OriModelEffort.light: 0, .medium: 128, .high: 384, .extra: 768][effort]!
            #expect(text == tier.providerID)
            #expect(calls.count == (budget == 0 ? 1 : 2))
            #expect(usage?.totalTokens == calls.count * 25)
            #expect(calls.last?.requiredTool == tool.name)
            #expect(calls.last?.tools == [tool])
            #expect(calls.last?.maximumOutputTokens == 4096 - budget)
            if budget > 0 {
                #expect(calls.first?.maximumOutputTokens == budget)
                #expect(calls.first?.tools.isEmpty == true)
            }
        }
    }
}
