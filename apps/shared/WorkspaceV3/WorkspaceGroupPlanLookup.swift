// Находит план группы по данным текущего разговора для отображения в чате.

import BlotDomain
import BlotWorkspace

extension WorkspaceStore {
    func groupPlan(for message: BlotV3.Message) -> WorkspaceGroupPlanProgress? {
        chatContent.plan(for: message)
    }
}
