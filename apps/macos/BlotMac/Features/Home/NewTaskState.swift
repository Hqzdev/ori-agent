// Хранит введённые данные новой задачи, пока пользователь остаётся в форме.

import BlotDesign
import Observation

@Observable
final class NewTaskState {
    var projectID = ""
    var draft = ""
}
