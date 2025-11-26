const trafficForm = document.getElementById('trafficForm');
const trafficStatus = document.getElementById('trafficStatus');
const resetButton = document.getElementById('resetStats');

const statTotal = document.getElementById('statTotal');
const statApproved = document.getElementById('statApproved');
const statRejected = document.getElementById('statRejected');
const statGeneratedLoans = document.getElementById('statGeneratedLoans');
const statGenerationDetails = document.getElementById('statGenerationDetails');

const statusKeys = ['SUBMITTED', 'PROCESSING', 'APPROVED', 'REJECTED'];
const termKeys = ['SHORT', 'MEDIUM', 'LONG'];
const statusBars = Object.fromEntries(statusKeys.map(key => [key, {
    bar: document.getElementById(`bar${key}`),
    label: document.getElementById(`count${key}`)
}]));

let statisticsSource;

const trendCtx = document.getElementById('statusTrend')?.getContext('2d');
const pieCtx = document.getElementById('statusPie')?.getContext('2d');
const termCtx = document.getElementById('termChart')?.getContext('2d');

const trendLabels = [];
const approvedSeries = [];
const rejectedSeries = [];
const maxTrendPoints = 40;

let statusTrendChart;
let statusPieChart;
let termChart;

initCharts();
initStatistics();

trafficForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    const button = trafficForm.querySelector('button');
    button.disabled = true;
    trafficStatus.textContent = 'Запускаем трафик...';
    try {
        const payload = {
            durationSeconds: Number(document.getElementById('trafficDuration').value),
            requestsPerSecond: Number(document.getElementById('trafficRps').value),
            delayMillis: Number(document.getElementById('trafficDelay').value)
        };
        const response = await fetch('/api/data/traffic', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        if (!response.ok) throw new Error('Не удалось запустить генератор');
        const summary = await response.json();
        trafficStatus.textContent =
            `Поток запущен: ${summary.scheduledRequests} заявок за ${summary.durationSeconds}с ` +
            `при ${summary.requestsPerSecond} req/s и задержке ${summary.delayMillis} мс.`;
    } catch (error) {
        trafficStatus.textContent = error.message;
    } finally {
        button.disabled = false;
    }
});

resetButton.addEventListener('click', async () => {
    resetButton.disabled = true;
    resetButton.textContent = 'Сбрасываем...';
    try {
        const response = await fetch('/api/statistics/reset', { method: 'POST' });
        if (!response.ok) throw new Error('Не удалось сбросить статистику');
    } catch (error) {
        alert(error.message);
    } finally {
        resetButton.disabled = false;
        resetButton.textContent = 'Сбросить статистику';
    }
});

function initCharts() {
    if (trendCtx) {
        statusTrendChart = new Chart(trendCtx, {
            type: 'line',
            data: {
                labels: [],
                datasets: [
                    {
                        label: 'Approved',
                        data: [],
                        borderColor: '#22c55e',
                        tension: 0.4
                    },
                    {
                        label: 'Rejected',
                        data: [],
                        borderColor: '#ef4444',
                        tension: 0.4
                    }
                ]
            },
            options: {
                responsive: true,
                animation: false,
                scales: {
                    y: { beginAtZero: true, ticks: { precision: 0 } }
                },
                plugins: {
                    legend: { position: 'bottom' }
                }
            }
        });
    }

    if (pieCtx) {
        statusPieChart = new Chart(pieCtx, {
            type: 'doughnut',
            data: {
                labels: statusKeys,
                datasets: [{
                    data: statusKeys.map(() => 0),
                    backgroundColor: ['#0ea5e9', '#fbbf24', '#22c55e', '#ef4444']
                }]
            },
            options: {
                responsive: true,
                animation: false,
                plugins: { legend: { position: 'bottom' } }
            }
        });
    }

    if (termCtx) {
        termChart = new Chart(termCtx, {
            type: 'bar',
            data: {
                labels: termKeys,
                datasets: [{
                    label: 'Количество',
                    data: termKeys.map(() => 0),
                    backgroundColor: '#3b82f6'
                }]
            },
            options: {
                responsive: true,
                animation: false,
                scales: {
                    y: { beginAtZero: true, ticks: { precision: 0 } }
                }
            }
        });
    }
}

async function initStatistics() {
    try {
        const response = await fetch('/api/statistics');
        if (response.ok) {
            const stats = await response.json();
            applyStatistics(stats);
        }
    } catch (error) {
        console.error('Не удалось загрузить статистику', error);
    }

    statisticsSource = new EventSource('/api/statistics/stream');
    statisticsSource.addEventListener('statistics', (event) => {
        const stats = JSON.parse(event.data);
        applyStatistics(stats);
    });
}

function applyStatistics(stats) {
    const statusCounts = stats.loansByStatus || {};
    const termCounts = stats.loansByTerm || {};
    const amountByStatus = stats.amountByStatus || {};
    const total = Object.values(statusCounts).reduce((acc, value) => acc + (value ?? 0), 0);
    const totalAmount = Object.values(amountByStatus).reduce((acc, value) => acc + Number(value || 0), 0);

    statTotal.textContent = total;
    statApproved.textContent = statusCounts.APPROVED ?? 0;
    statRejected.textContent = statusCounts.REJECTED ?? 0;
    statGeneratedLoans.textContent = totalAmount.toLocaleString('ru-RU') + ' ₽';
    statGenerationDetails.textContent =
        `Заявок: ${total} • Short/Med/Long: ${termCounts.SHORT ?? 0} / ${termCounts.MEDIUM ?? 0} / ${termCounts.LONG ?? 0}`;

    updateStatusBars(statusCounts, total);
    updateTrendChart(statusCounts);
    updatePieChart(statusCounts);
    updateTermChart(termCounts);
}

function updateStatusBars(counts, total) {
    const safeTotal = total > 0 ? total : 1;
    statusKeys.forEach((key) => {
        const value = counts[key] ?? 0;
        statusBars[key].bar.style.width = `${(value / safeTotal) * 100}%`;
        statusBars[key].label.textContent = value;
    });
}

function updateTrendChart(counts) {
    if (!statusTrendChart) return;
    const label = new Date().toLocaleTimeString();
    trendLabels.push(label);
    approvedSeries.push(counts.APPROVED ?? 0);
    rejectedSeries.push(counts.REJECTED ?? 0);
    if (trendLabels.length > maxTrendPoints) {
        trendLabels.shift();
        approvedSeries.shift();
        rejectedSeries.shift();
    }
    statusTrendChart.data.labels = [...trendLabels];
    statusTrendChart.data.datasets[0].data = [...approvedSeries];
    statusTrendChart.data.datasets[1].data = [...rejectedSeries];
    statusTrendChart.update();
}

function updatePieChart(counts) {
    if (!statusPieChart) return;
    statusPieChart.data.datasets[0].data = statusKeys.map(key => counts[key] ?? 0);
    statusPieChart.update();
}

function updateTermChart(termCounts) {
    if (!termChart) return;
    termChart.data.datasets[0].data = termKeys.map(key => termCounts[key] ?? 0);
    termChart.update();
}

window.addEventListener('beforeunload', () => {
    if (statusEventSource) statusEventSource.close();
    if (statisticsSource) statisticsSource.close();
});
