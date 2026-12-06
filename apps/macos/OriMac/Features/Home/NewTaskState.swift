// Хранит введённые данные новой задачи, пока пользователь остаётся в форме.

import OriDesign
import Observation

@Observable
final class NewTaskState {
    var projectID = ""
    var draft = ""
}
