# `CommandDispatcher.java`

Находит зарегистрированный обработчик команды v2 и выполняет его в транзакции с квитанцией. Повтор с тем же ID и содержимым возвращает сохранённую квитанцию.

[Исходник: `backend/application/src/dev/ori/application/workspace/commands/CommandDispatcher.java`](../../../../../../../../../../backend/application/src/dev/ori/application/workspace/commands/CommandDispatcher.java)

Модуль: [application](../../../../../../../../README.md). Раздел: [Команды и каталог инструментов](index.md).

## Связанные файлы

- [WorkspaceStore](../../ports/WorkspaceStore.java.md)
- [Records](../Records.java.md)
- [WorkspaceController](../../../../../../../../../api/src/main/java/dev/ori/api/workspace/controllers/WorkspaceController.java.md)
