(async () => {
  const { element, fileLink, showSource, rawLink, catalog, lessonFor, local } = window.DefenseStudy;
  const lessons = window.DefenseLessons;

  class Trainer {
    constructor() {
      this.ui = Object.fromEntries([...document.querySelectorAll('[id]')].map(node => [node.id, node]));
      this.progress = this.loadProgress();
      this.current = null;
      this.shown = new Set();
      this.repeatOnly = false;
      this.records = [];
    }

    loadProgress() {
      try { return new Map(JSON.parse(localStorage.getItem('ori-defense-progress') || '[]')); }
      catch { return new Map(); }
    }

    async start() {
      const ui = this.ui;
      for (const area of new Set(lessons.map(lesson => lesson.area))) ui.area.append(new Option(area, area));
      ui.mode.value = 'prepared';
      ui.mode.options[1].disabled = true;
      ui.mode.options[2].disabled = true;
      ui.mode.addEventListener('change', () => this.changeMode());
      ui.area.addEventListener('change', () => this.changeMode());
      ui['next-question'].addEventListener('click', () => this.next());
      ui.reveal.addEventListener('click', () => this.reveal());
      ui.known.addEventListener('click', () => this.mark('known'));
      ui.retry.addEventListener('click', () => this.mark('repeat'));
      ui.repeat.addEventListener('click', () => {
        this.repeatOnly = !this.repeatOnly;
        this.shown.clear();
        this.next();
      });
      ui['code-panel'].addEventListener('toggle', () => {
        if (ui['code-panel'].open && this.current) this.loadSource();
      });
      this.next(false);
      ui.availability.textContent = local ? 'Загружаем каталог исходников…' : 'Случайные вопросы по всему коду доступны через локальный сервер.';
      const data = await catalog();
      if (data) {
        this.records = data.records;
        ui.mode.options[1].disabled = false;
        ui.mode.options[2].disabled = false;
        ui.availability.textContent = '';
        if (this.current && ui['code-panel'].open) {
          delete ui.source.dataset.loaded;
          this.loadSource();
        }
      } else {
        ui.availability.textContent = 'Случайные вопросы по всему коду доступны через локальный сервер.';
      }
    }

    changeMode() {
      this.repeatOnly = false;
      this.shown.clear();
      this.ui.area.disabled = this.ui.mode.value !== 'prepared';
      this.next();
    }

    pool() {
      const { mode, area } = this.ui;
      if (mode.value === 'prepared') return lessons.filter(lesson => !area.value || lesson.area === area.value);
      if (mode.value === 'file') return this.records.filter(record => record.preview).map(record => ({
        path: record.path, area: 'Случайный файл', question: 'За что отвечает этот файл?',
        answer: 'Посмотри, в какой папке лежит файл. Назови его главную задачу. Покажи функцию или часть файла, по которой это видно.',
      }));
      return this.records.flatMap(record => record.symbols.filter(([, , kind]) => kind === 'function').map(([line, name]) =>
        lessonFor(record.path, name) || {
          path: record.path, line, name, area: 'Случайная функция', question: 'Что делает ' + name + '()?',
          answer: 'Покажи входные данные и результат. Покажи главную проверку. Скажи, что меняется после вызова и какая функция вызывается дальше.',
        }));
    }

    key(card) {
      return JSON.stringify([card.path, card.name || '', card.line || 0]);
    }

    next(moveFocus = true) {
      const pool = this.pool();
      let candidates = this.repeatOnly ? pool.filter(card => this.progress.get(this.key(card)) === 'repeat') : pool;
      if (!candidates.length && this.repeatOnly) {
        this.repeatOnly = false;
        candidates = pool;
      }
      if (!candidates.length) return;
      const fresh = candidates.filter(card => !this.shown.has(this.key(card)));
      if (!fresh.length) this.shown.clear();
      const alternative = candidates.filter(card => !this.current || this.key(card) !== this.key(this.current));
      const choices = fresh.length ? fresh : alternative.length ? alternative : candidates;
      this.current = choices[Math.floor(Math.random() * choices.length)];
      this.shown.add(this.key(this.current));
      this.render(moveFocus);
    }

    line(card) {
      return card.line || this.records.find(record => record.path === card.path)?.symbols.find(([, name]) => name === card.name)?.[0];
    }

    render(moveFocus) {
      const { current, ui } = this;
      ui.topic.textContent = current.area;
      ui.question.textContent = current.question;
      ui.path.textContent = current.path + (current.name ? ' · ' + current.name + '()' : '');
      ui['code-panel'].open = false;
      ui['followup-panel'].open = false;
      ui.source.replaceChildren();
      delete ui.source.dataset.loaded;
      ui['answer-panel'].hidden = true;
      ui.reveal.setAttribute('aria-expanded', 'false');
      ui.reveal.textContent = 'Показать разбор';
      ui.feedback.textContent = '';
      this.stats();
      if (moveFocus) ui.question.focus({ preventScroll: true });
    }

    loadSource() {
      const target = this.ui.source;
      if (target.dataset.loaded) return;
      target.dataset.loaded = 'true';
      const { path } = this.current;
      const anchor = element('a', 'Открыть исходник целиком');
      anchor.href = rawLink(path);
      anchor.target = '_blank';
      anchor.rel = 'noopener';
      const preview = element('div');
      target.append(preview, anchor);
      if (local) showSource(preview, path, this.line(this.current));
    }

    reveal() {
      const { current, ui } = this;
      const visible = ui['answer-panel'].hidden;
      ui['answer-panel'].hidden = !visible;
      ui.reveal.setAttribute('aria-expanded', String(visible));
      ui.reveal.textContent = visible ? 'Скрыть разбор' : 'Показать разбор';
      if (!visible) return;
      ui['answer-label'].textContent = current.followup ? 'Разбор' : 'Что проверить в своём ответе';
      ui.answer.textContent = current.answer;
      ui['followup-panel'].hidden = !current.followup;
      ui.followup.textContent = current.followup || '';
      ui.check.textContent = current.check || '';
      ui['note-link'].href = fileLink(current.path, this.line(current));
    }

    mark(status) {
      this.progress.set(this.key(this.current), status);
      try { localStorage.setItem('ori-defense-progress', JSON.stringify([...this.progress])); }
      catch { /* File mode may prohibit browser storage. */ }
      this.stats();
      this.ui.feedback.textContent = status === 'known' ? 'Вопрос отмечен как разобранный.' : 'Вопрос добавлен на повторение.';
    }

    stats() {
      const values = [...this.progress.values()];
      this.ui.solved.textContent = values.filter(value => value === 'known').length;
      this.ui['repeat-count'].textContent = values.filter(value => value === 'repeat').length;
      this.ui.repeat.disabled = !this.repeatOnly && !this.pool().some(card => this.progress.get(this.key(card)) === 'repeat');
      this.ui.repeat.textContent = this.repeatOnly ? 'Все вопросы режима' : 'Повторить отмеченное';
    }
  }

  await new Trainer().start();
})();
