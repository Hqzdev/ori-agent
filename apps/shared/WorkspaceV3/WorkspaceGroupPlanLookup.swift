// Находит план группы по данным текущего разговора для отображения в чате.

import OriDomain
import OriWorkspace

extension WorkspaceStore {
    // Возвращает план группы при наличии данных.
    func groupPlan(for message: OriV3.Message) -> WorkspaceGroupPlanProgress? {
        chatContent.plan(for: message)
    }
}
