const root = document.documentElement;
const byId = id => document.getElementById(id);

const theme = byId('theme');
const label = () => { theme.textContent = root.dataset.theme === 'dark' ? 'Light mode' : 'Dark mode'; };
theme.onclick = () => {
	root.dataset.theme = root.dataset.theme === 'dark' ? 'light' : 'dark';
	localStorage.setItem('theme', root.dataset.theme);
	label();
};
label();

byId('menu').onclick = event => {
	const open = byId('sidebar').classList.toggle('open');
	event.currentTarget.setAttribute('aria-expanded', open);
};

const toggle = byId('toc-toggle');
if (toggle) {
	toggle.onclick = () => { toggle.textContent = document.querySelector('.toc').classList.toggle('closed') ? 'show' : 'hide'; };
}

const articles = [...new Set(PAGES.map(([, url]) => url.split('#')[0]))].filter(url => url !== 'index.html');
byId('random').onclick = event => {
	event.preventDefault();
	location.href = articles[Math.floor(Math.random() * articles.length)];
};

const query = byId('query');
const results = byId('results');

/** Titles that start with the text come first, then titles with a word that does, then the rest. */
function find(text) {
	const wanted = text.trim().toLowerCase();
	if (!wanted) return [];
	const rank = ([name, , page]) => {
		const title = name.toLowerCase();
		const at = title.startsWith(wanted) ? 0 : title.includes(' ' + wanted) ? 1 : title.includes(wanted) ? 2 : 9;
		return at + (name === page ? 0 : 0.5);
	};
	return PAGES.map(entry => [rank(entry), entry]).filter(([r]) => r < 9).sort((a, b) => a[0] - b[0]).slice(0, 10).map(([, entry]) => entry);
}

function show() {
	results.replaceChildren(...find(query.value).map(([name, url, page]) => {
		const link = document.createElement('a');
		link.href = url;
		link.textContent = name;
		if (name !== page) {
			const where = document.createElement('small');
			where.textContent = page;
			link.append(where);
		}
		const item = document.createElement('li');
		item.append(link);
		return item;
	}));
	results.hidden = !results.children.length;
}
query.oninput = show;
query.onfocus = show;
query.onkeydown = event => { if (event.key === 'Escape') results.hidden = true; };
document.addEventListener('click', event => { if (!event.target.closest('#search')) results.hidden = true; });
byId('search').onsubmit = event => {
	event.preventDefault();
	const [first] = find(query.value);
	if (first) location.href = first[1];
};
