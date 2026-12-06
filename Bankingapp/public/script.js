/* ===========================================================
   SETTINGS
   =========================================================== */
const STUDENT_NAME = 'Assefa Altaye';

/* Menu names shown in the header */
const menuTitles = {
  customer: 'Customer',
  account: 'Account',
  transfer: 'Transfer',
  transaction: 'Transaction',
  branch: 'Branch',
  employee: 'Employee',
  loan: 'Loan',
  report: 'Report',
};

/* The 7 reports: title and the inputs each one needs.
   "source" means the drop-down list comes from the database (/api/options). */
const reportInfo = {
  1: {
    title: 'Accounts of a customer',
    controls: [
      {
        id: 'customer',
        label: 'Customer',
        type: 'select',
        source: 'customers',
      },
    ],
  },
  2: {
    title: 'Transactions of an account in a period',
    controls: [
      { id: 'account', label: 'Account', type: 'select', source: 'accounts' },
      { id: 'from', label: 'From', type: 'date', value: '2025-01-01' },
      { id: 'to', label: 'To', type: 'date', value: '2025-03-31' },
    ],
  },
  3: {
    title: 'Customers with a balance above an amount',
    controls: [
      { id: 'min', label: 'Balance greater than', type: 'number', value: 5000 },
    ],
  },
  4: {
    title: 'Approved loans of a customer in a branch',
    controls: [
      { id: 'branch', label: 'Branch', type: 'select', source: 'branches' },
      {
        id: 'customer',
        label: 'Customer',
        type: 'select',
        source: 'customers',
        allText: 'All customers',
      },
    ],
  },
  5: { title: 'Total deposits and withdrawals per branch', controls: [] },
  6: {
    title: 'Employees at a branch',
    controls: [
      { id: 'branch', label: 'Branch', type: 'select', source: 'branches' },
    ],
  },
  7: {
    title: 'Customers with multiple accounts or accounts and loans',
    controls: [],
  },
};

/* ===========================================================
   HELPERS
   =========================================================== */
function todayString() {
  const d = new Date();
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return d.getFullYear() + '-' + mm + '-' + dd;
}

/* Builds the plain-text table: column titles, a dashed line, then one line per row. */
function buildTable(headers, rows) {
  // each column is as wide as its longest value, plus 4 spaces
  const widths = headers.map((h, i) => {
    let w = h.length;
    rows.forEach((r) => {
      w = Math.max(w, String(r[i]).length);
    });
    return w + 4;
  });

  const line = (cells) =>
    cells
      .map((c, i) => String(c).padEnd(widths[i]))
      .join('')
      .trimEnd();

  let text = line(headers) + '\n';
  text += line(headers.map((h) => '-'.repeat(h.length))) + '\n';
  if (rows.length === 0) {
    text += '(no records found)\n';
  } else {
    rows.forEach((r) => {
      text += line(r) + '\n';
    });
  }
  return text;
}

/* ===========================================================
   STATE
   =========================================================== */
let currentMenu = 'customer'; // which menu item is clicked
let currentReport = 1; // which report is chosen (Report menu only)
let inputValues = {}; // current values of the report inputs
let options = null; // drop-down lists from the database
let requestId = 0; // lets us ignore slow, outdated answers

/* 
   FETCH DATA FROM THE JAVA SERVER
   */
async function getJson(url) {
  const response = await fetch(url);
  const data = await response.json();
  if (!response.ok) {
    throw new Error(data.error || 'Request failed');
  }
  return data;
}

/* Header: student name, clicked menu, today's date */
function showHeader() {
  const menuText =
    currentMenu === 'report'
      ? 'Report ' + currentReport + ': ' + reportInfo[currentReport].title
      : menuTitles[currentMenu];

  document.getElementById('student-name').textContent =
    'Student Name: ' + STUDENT_NAME;
  document.getElementById('menu-name').textContent = menuText;
  document.getElementById('today').textContent =
    "Today's date: " + todayString();
}

/* Ask the server for the data of the clicked menu and show it */
async function loadData() {
  const thisRequest = ++requestId;
  const output = document.getElementById('report');

  let url;
  if (currentMenu === 'report') {
    url =
      '/api/report/' + currentReport + '?' + new URLSearchParams(inputValues);
  } else {
    url = '/api/' + currentMenu;
  }

  showHeader();
  output.textContent = 'Loading...';

  try {
    const data = await getJson(url);
    if (thisRequest !== requestId) return; // a newer click already replaced this one
    output.textContent = buildTable(data.headers, data.rows);
  } catch (error) {
    if (thisRequest !== requestId) return;
    output.textContent =
      'Could not load data.\n' +
      error.message +
      '\n\nCheck that MySQL and the Java server are running.';
  }
}

/* 
   INPUTS ABOVE THE DATA (Report menu only)
   */
function addControl(box, c, onChange) {
  const wrapper = document.createElement('label');
  wrapper.textContent = c.label + ' ';

  let input;
  if (c.type === 'select') {
    input = document.createElement('select');
    c.options.forEach((o) => {
      const opt = document.createElement('option');
      opt.value = o.value;
      opt.textContent = o.text;
      input.appendChild(opt);
    });
  } else {
    input = document.createElement('input');
    input.type = c.type;
  }
  input.value = c.value;
  input.addEventListener('input', () => onChange(input.value));

  wrapper.appendChild(input);
  box.appendChild(wrapper);
}

async function showControls() {
  const box = document.getElementById('controls');
  box.innerHTML = '';
  inputValues = {};

  if (currentMenu !== 'report') return;

  // load the drop-down lists once (customers, accounts, branches)
  if (options === null) {
    try {
      options = await getJson('/api/options');
    } catch (error) {
      return; // loadData() shows the error message
    }
  }
  if (currentMenu !== 'report') return; // user clicked another menu meanwhile

  // 1. choose which report to show
  addControl(
    box,
    {
      label: 'Choose report',
      type: 'select',
      value: currentReport,
      options: Object.keys(reportInfo).map((n) => ({
        value: n,
        text: 'Report ' + n + ': ' + reportInfo[n].title,
      })),
    },
    async (value) => {
      currentReport = Number(value);
      await showControls();
      loadData();
    },
  );

  // 2. inputs for the chosen report
  reportInfo[currentReport].controls.forEach((c) => {
    let list = c.options;
    let value = c.value;

    if (c.source) {
      list = options[c.source].slice();
      if (c.allText) list.unshift({ value: 'all', text: c.allText });
      value = list.length > 0 ? list[0].value : '';
    }

    inputValues[c.id] = value;
    addControl(
      box,
      { label: c.label, type: c.type, options: list, value: value },
      (newValue) => {
        inputValues[c.id] = newValue;
        loadData();
      },
    );
  });
}

/* 
   MENU CLICKS
  */
document.querySelectorAll('#menu button').forEach((button) => {
  button.addEventListener('click', async () => {
    document
      .querySelectorAll('#menu button')
      .forEach((b) => b.classList.remove('active'));
    button.classList.add('active');
    currentMenu = button.dataset.menu;

    await showControls(); // inputs first, so the report has its values
    loadData();
  });
});

loadData(); // show the Customer table when the page opens
