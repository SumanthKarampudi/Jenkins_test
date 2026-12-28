const $ = (id) => document.getElementById(id);
let tasks = [];
let pending = null;
let seen = new Set();

async function call(url, options = {}) {
  const res = await fetch(url, { ...options, headers: { 'X-Requested-With': 'taskboard' } });
  if (!res.ok) throw new Error(`Request failed (${res.status})`);
  return res;
}

async function run(action) {
  try {
    $('message').textContent = '';
    if (action) await action();
    tasks = await (await call('api/tasks')).json();
    render();
  } catch (e) {
    $('message').textContent = `${e.message}. Reload the page and try again.`;
  }
}

const toggle = (id) => run(() => call(`api/tasks?id=${id}`, { method: 'PUT' }));
const add = (title) => run(() => call('api/tasks', { method: 'POST', body: new URLSearchParams({ title }) }));

function render() {
  const live = tasks.filter((t) => t.id !== pending?.id);
  const done = live.filter((t) => t.done).length;
  const percent = live.length ? Math.round((done / live.length) * 100) : 0;
  $('percent').textContent = `${percent}%`;
  $('ring').style.setProperty('--p', `${percent}%`);
  $('ring').setAttribute('aria-label', `${percent}% complete`);
  $('count').textContent = `${live.length - done} to do, ${done} done`;
  const query = $('search').value.toLowerCase();
  const shown = live.filter((t) => t.title.toLowerCase().includes(query));
  $('open').replaceChildren(...shown.filter((t) => !t.done).map(card));
  $('done').replaceChildren(...shown.filter((t) => t.done).map(card));
  seen = new Set(tasks.map((t) => t.id));
}

function button(label, onClick) {
  const b = document.createElement('button');
  b.type = 'button';
  b.textContent = label;
  b.onclick = onClick;
  return b;
}

function card(task) {
  const li = document.createElement('li');
  li.draggable = true;
  if (!seen.has(task.id)) li.className = 'new';
  li.ondragstart = (e) => e.dataTransfer.setData('text/plain', task.id);
  const text = document.createElement('span');
  text.textContent = task.title;
  li.append(text, button(task.done ? 'Reopen' : 'Mark done', () => toggle(task.id)), button('Delete', () => remove(task)));
  return li;
}

async function flush() {
  if (!pending) return;
  const { id, timer } = pending;
  clearTimeout(timer);
  await run(() => call(`api/tasks?id=${id}`, { method: 'DELETE' }));
  if (pending?.id === id) {
    pending = null;
    $('toast').hidden = true;
  }
}

async function remove(task) {
  await flush();
  pending = { id: task.id, timer: setTimeout(flush, 4000) };
  $('toast').querySelector('span').textContent = 'Task deleted';
  $('toast').hidden = false;
  render();
}

$('toast').querySelector('button').onclick = () => {
  clearTimeout(pending?.timer);
  pending = null;
  $('toast').hidden = true;
  render();
};

$('form').onsubmit = (event) => {
  event.preventDefault();
  add($('title').value);
  $('title').value = '';
};

document.querySelectorAll('.chip').forEach((c) => { c.onclick = () => add(c.textContent); });
$('search').oninput = render;
$('theme').onclick = () => {
  const root = document.documentElement;
  root.dataset.theme = root.dataset.theme === 'dark' ? 'light' : 'dark';
};

document.querySelectorAll('section').forEach((column) => {
  column.ondragover = (e) => { e.preventDefault(); column.classList.add('over'); };
  column.ondragleave = () => column.classList.remove('over');
  column.ondrop = (e) => {
    e.preventDefault();
    column.classList.remove('over');
    const task = tasks.find((t) => t.id === Number(e.dataTransfer.getData('text/plain')));
    if (task && String(task.done) !== column.dataset.done) toggle(task.id);
  };
});

run();
