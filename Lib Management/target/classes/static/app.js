/* =========================================================
   Shelfwise frontend. Plain JavaScript, no libraries.
   It only talks to our Spring Boot REST API with fetch().
   1. API helper          5. Members
   2. Page state          6. Loans
   3. Loading data        7. Tabs, theme, dialogs, toasts
   4. Stats and books     8. Forms (add book, add member, borrow)
   ========================================================= */

// ---------- 1. API helper ----------
// Calls our API and returns the JSON. If the server sends an error,
// it throws the messages from our GlobalExceptionHandler.
async function api(method, url, body) {
    const response = await fetch(url, {
        method: method,
        headers: { "Content-Type": "application/json" },
        body: body ? JSON.stringify(body) : undefined
    });
    if (response.status === 204) return null;          // DELETE returns no body
    const data = await response.json();
    if (!response.ok) {
        throw new Error(data.messages ? data.messages.join(", ") : "Something went wrong");
    }
    return data;
}

// ---------- 2. Page state ----------
const state = {
    books: [],          // all books (for stats and the borrow drop-down)
    members: [],
    loans: [],
    overdueIds: new Set(),
    loanFilter: "ALL",
    search: ""
};

// Escape text before putting it in HTML, so a title like "<b>" can't break the page
function escapeHtml(text) {
    const div = document.createElement("div");
    div.textContent = text == null ? "" : String(text);
    return div.innerHTML;
}

// Same id always gets the same pair of colours for its cover or avatar
const PALETTE = [
    ["#7c5cff", "#22d3ee"], ["#f472b6", "#fb923c"], ["#34d399", "#3b82f6"],
    ["#f59e0b", "#ef4444"], ["#06b6d4", "#8b5cf6"], ["#ec4899", "#8b5cf6"]
];
function colourStyle(id) {
    const [c1, c2] = PALETTE[id % PALETTE.length];
    return `--c1:${c1};--c2:${c2}`;
}

function initials(name) {
    return name.split(" ").filter(Boolean).slice(0, 2).map(word => word[0].toUpperCase()).join("");
}

function formatDate(isoDate) {
    if (!isoDate) return "-";
    return new Date(isoDate + "T00:00:00").toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });
}

// ---------- 3. Loading data ----------
async function loadAll() {
    try {
        // Four API calls at the same time
        const [books, members, loans, overdue] = await Promise.all([
            api("GET", "/api/books"),
            api("GET", "/api/members"),
            api("GET", "/api/loans"),
            api("GET", "/api/loans/overdue")
        ]);
        state.books = books;
        state.members = members;
        state.loans = loans;
        state.overdueIds = new Set(overdue.map(loan => loan.id));

        renderStats();
        await renderBooks();
        renderMembers();
        renderLoans();
        fillBorrowDropdowns();
    } catch (error) {
        toast("Could not reach the server: " + error.message, true);
    }
}

// ---------- 4. Stats and books ----------
function renderStats() {
    const available = state.books.reduce((sum, book) => sum + book.availableCopies, 0);
    const borrowed = state.loans.filter(loan => loan.status === "BORROWED").length;

    countUp("statTitles", state.books.length);
    countUp("statAvailable", available);
    countUp("statBorrowed", borrowed);
    countUp("statOverdue", state.overdueIds.size);
    document.getElementById("activeLoanCount").textContent = borrowed;
}

// Animates a number from its current value to the new one
function countUp(elementId, target) {
    const element = document.getElementById(elementId);
    const start = Number(element.textContent) || 0;
    const duration = 700;
    const startTime = performance.now();

    function step(now) {
        const progress = Math.min((now - startTime) / duration, 1);
        const eased = 1 - Math.pow(1 - progress, 3);   // fast at first, slow at the end
        element.textContent = Math.round(start + (target - start) * eased);
        if (progress < 1) requestAnimationFrame(step);
    }
    requestAnimationFrame(step);
}

async function renderBooks() {
    // When searching, ask the server (GET /api/books?search=...)
    const books = state.search
        ? await api("GET", "/api/books?search=" + encodeURIComponent(state.search))
        : state.books;

    const grid = document.getElementById("bookGrid");
    grid.innerHTML = books.map((book, index) => {
        const percent = Math.round((book.availableCopies / book.totalCopies) * 100);
        const outOfStock = book.availableCopies === 0;
        return `
        <article class="book-card" style="--i:${index}">
            <div class="cover" style="${colourStyle(book.id)}">
                <span class="cover-letter">${escapeHtml(book.title.charAt(0))}</span>
                <span class="badge ${outOfStock ? "out" : ""}">${outOfStock ? "Out of stock" : book.availableCopies + " left"}</span>
            </div>
            <div class="book-body">
                <h3 class="book-title">${escapeHtml(book.title)}</h3>
                <p class="book-author">${escapeHtml(book.author)}</p>
                <span class="book-isbn">ISBN ${escapeHtml(book.isbn)}</span>
                <div class="stock">
                    <div class="stock-row"><span>Available</span><span>${book.availableCopies} / ${book.totalCopies}</span></div>
                    <div class="stock-bar"><div class="stock-fill ${percent <= 34 ? "low" : ""}" data-width="${percent}"></div></div>
                </div>
                <div class="book-actions">
                    <button class="button primary small" onclick="openBorrow(${book.id})" ${outOfStock ? "disabled" : ""}>Borrow</button>
                    <button class="button ghost small danger-text" onclick="deleteBook(${book.id})" title="Delete book">Delete</button>
                </div>
            </div>
        </article>`;
    }).join("");

    document.getElementById("booksEmpty").classList.toggle("hidden", books.length > 0);

    // Start the stock bars at 0 and let CSS animate them to their real width
    setTimeout(() => {
        grid.querySelectorAll(".stock-fill").forEach(bar => bar.style.width = bar.dataset.width + "%");
    }, 50);
}

async function deleteBook(bookId) {
    const book = state.books.find(b => b.id === bookId);
    if (!confirm(`Delete "${book.title}"?`)) return;
    try {
        await api("DELETE", `/api/books/${bookId}`);
        toast(`Deleted "${book.title}"`);
        await loadAll();
    } catch (error) {
        toast(error.message, true);     // e.g. 409: book has loan history
    }
}

// ---------- 5. Members ----------
function renderMembers() {
    document.getElementById("memberGrid").innerHTML = state.members.map((member, index) => {
        const activeLoans = state.loans.filter(loan => loan.member.id === member.id && loan.status === "BORROWED").length;
        return `
        <article class="member-card" style="--i:${index}">
            <div class="avatar" style="${colourStyle(member.id + 2)}">${escapeHtml(initials(member.name))}</div>
            <div class="member-info">
                <h4>${escapeHtml(member.name)}</h4>
                <p>${escapeHtml(member.email)}</p>
                <p>Member since ${formatDate(member.joinedOn)}</p>
            </div>
            <div class="member-books"><strong>${activeLoans}</strong>of 3 books</div>
        </article>`;
    }).join("");
}

// ---------- 6. Loans ----------
function loanStatus(loan) {
    if (loan.status === "RETURNED") return "RETURNED";
    return state.overdueIds.has(loan.id) ? "OVERDUE" : "BORROWED";
}

function renderLoans() {
    // Newest loans first, then apply the chosen filter chip
    const loans = [...state.loans]
        .sort((a, b) => b.id - a.id)
        .filter(loan => state.loanFilter === "ALL" || loanStatus(loan) === state.loanFilter);

    document.getElementById("loanList").innerHTML = loans.map((loan, index) => {
        const status = loanStatus(loan);
        return `
        <div class="loan-row ${status.toLowerCase()}" style="--i:${index}">
            <div class="avatar" style="${colourStyle(loan.member.id + 2)}">${escapeHtml(initials(loan.member.name))}</div>
            <div class="loan-main">
                <h4>${escapeHtml(loan.book.title)}</h4>
                <p>${escapeHtml(loan.member.name)} · <span class="status ${status}">${status}</span></p>
            </div>
            <div class="loan-meta">Borrowed<strong>${formatDate(loan.borrowDate)}</strong></div>
            <div class="loan-meta">${status === "RETURNED" ? "Fine paid" : "Due"}
                <strong>${status === "RETURNED" ? "₹" + loan.fine : formatDate(loan.dueDate)}</strong></div>
            <div>${status === "RETURNED"
                ? `<span class="loan-meta">Returned<strong>${formatDate(loan.returnDate)}</strong></span>`
                : `<button class="button primary small" onclick="returnBook(${loan.id})">Return</button>`}</div>
        </div>`;
    }).join("");

    document.getElementById("loansEmpty").classList.toggle("hidden", loans.length > 0);
}

async function returnBook(loanId) {
    try {
        const loan = await api("PUT", `/api/loans/${loanId}/return`);
        toast(loan.fine > 0
            ? `Returned "${loan.book.title}". Late fine: ₹${loan.fine}`
            : `Returned "${loan.book.title}" on time. No fine`);
        await loadAll();
    } catch (error) {
        toast(error.message, true);
    }
}

document.getElementById("loanFilters").addEventListener("click", event => {
    const chip = event.target.closest(".chip");
    if (!chip) return;
    document.querySelectorAll("#loanFilters .chip").forEach(c => c.classList.toggle("active", c === chip));
    state.loanFilter = chip.dataset.filter;
    renderLoans();
});

// ---------- 7. Tabs, theme, dialogs, toasts ----------
function moveTabIndicator(tab) {
    const indicator = document.getElementById("tabIndicator");
    indicator.style.left = tab.offsetLeft + "px";
    indicator.style.width = tab.offsetWidth + "px";
}

document.getElementById("tabs").addEventListener("click", event => {
    const tab = event.target.closest(".tab");
    if (!tab) return;
    document.querySelectorAll(".tab").forEach(t => t.classList.toggle("active", t === tab));
    document.querySelectorAll(".panel").forEach(panel =>
        panel.classList.toggle("active", panel.id === "panel-" + tab.dataset.tab));
    moveTabIndicator(tab);
});
window.addEventListener("resize", () => moveTabIndicator(document.querySelector(".tab.active")));

// Theme: saved in localStorage so the browser remembers it
const savedTheme = localStorage.getItem("theme");
if (savedTheme) document.documentElement.dataset.theme = savedTheme;
document.getElementById("themeToggle").addEventListener("click", () => {
    const next = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
    document.documentElement.dataset.theme = next;
    localStorage.setItem("theme", next);
});

// Any button with data-open="someDialogId" opens that dialog; data-close closes it
document.querySelectorAll("[data-open]").forEach(button =>
    button.addEventListener("click", () => document.getElementById(button.dataset.open).showModal()));
document.querySelectorAll("[data-close]").forEach(button =>
    button.addEventListener("click", () => button.closest("dialog").close()));

function toast(message, isError) {
    const box = document.createElement("div");
    box.className = "toast" + (isError ? " error" : "");
    box.textContent = message;
    document.getElementById("toasts").appendChild(box);
    setTimeout(() => {
        box.classList.add("leaving");                       // play the exit animation
        box.addEventListener("animationend", () => box.remove());
    }, 3500);
}

// Search: wait until the user stops typing for 300 ms ("debounce"), then ask the server
let searchTimer;
document.getElementById("searchInput").addEventListener("input", event => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(async () => {
        state.search = event.target.value.trim();
        try {
            await renderBooks();
        } catch (error) {
            toast(error.message, true);
        }
    }, 300);
});

// ---------- 8. Forms ----------
function fillBorrowDropdowns(selectedBookId) {
    document.getElementById("borrowMember").innerHTML = state.members.map(member =>
        `<option value="${member.id}">${escapeHtml(member.name)}</option>`).join("");
    document.getElementById("borrowBook").innerHTML = state.books.map(book =>
        `<option value="${book.id}" ${book.availableCopies === 0 ? "disabled" : ""} ${book.id === selectedBookId ? "selected" : ""}>
            ${escapeHtml(book.title)} (${book.availableCopies} left)</option>`).join("");
}

// Borrow button on a book card: open the dialog with that book already chosen
function openBorrow(bookId) {
    fillBorrowDropdowns(bookId);
    document.getElementById("borrowDialog").showModal();
}

// One function for all three forms: send the data, close the dialog, reload
function handleForm(formId, buildRequest, successMessage) {
    const form = document.getElementById(formId);
    // Errors show inside the dialog, because a pop-up dialog sits above the toasts
    const errorBox = document.createElement("p");
    errorBox.className = "form-error hidden";
    form.querySelector(".dialog-actions").before(errorBox);
    form.closest("dialog").addEventListener("close", () => errorBox.classList.add("hidden"));

    form.addEventListener("submit", async event => {
        event.preventDefault();
        errorBox.classList.add("hidden");
        try {
            const [method, url, body] = buildRequest(form);
            const result = await api(method, url, body);
            toast(successMessage(result));
            form.closest("dialog").close();
            if (formId !== "borrowForm") form.reset();
            await loadAll();
        } catch (error) {
            // dialog stays open so the user can fix it; it shakes to show the error
            errorBox.textContent = error.message;
            errorBox.classList.remove("hidden");
            const dialog = form.closest("dialog");
            dialog.classList.remove("shake");
            void dialog.offsetWidth;                 // restart the animation
            dialog.classList.add("shake");
        }
    });
}

handleForm("bookForm", form => ["POST", "/api/books", {
    title: form.elements.title.value,
    author: form.elements.author.value,
    isbn: form.elements.isbn.value,
    totalCopies: Number(form.elements.totalCopies.value)
}], book => `Added "${book.title}"`);

handleForm("memberForm", form => ["POST", "/api/members", {
    name: form.elements.name.value,
    email: form.elements.email.value,
    phone: form.elements.phone.value
}], member => `Welcome, ${member.name}!`);

handleForm("borrowForm", () => ["POST", "/api/loans/borrow", {
    memberId: Number(document.getElementById("borrowMember").value),
    bookId: Number(document.getElementById("borrowBook").value)
}], loan => `${loan.member.name} borrowed "${loan.book.title}". Due ${formatDate(loan.dueDate)}`);

// ---------- Start ----------
document.getElementById("bookGrid").innerHTML = '<div class="skeleton"></div>'.repeat(4);   // shimmer while loading
moveTabIndicator(document.querySelector(".tab.active"));
loadAll();
