import { useEffect, useState } from "react";
import { flushSync } from "react-dom";

import {
    BarChart,
    Bar,
    PieChart,
    Pie,
    Cell,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    ResponsiveContainer
} from "recharts";

import {
    getReportAnalytics,
    generateReport
} from "../../services/impactService.js";

import ReportBanner from "../../assets/reportbanner.svg";
import SDG12Logo from "../../assets/sdg12.webp";

import "./SustainabilityReport.css";

const COLORS = [
    "#245D43",
    "#80AC78",
    "#D7AC60",
    "#46778E",
    "#BBD5B1",
    "#C88181",
    "#8B83B5"
];

const ringgit = new Intl.NumberFormat("en-MY", {
    style: "currency",
    currency: "MYR"
});

const periods = [
    { value: "ALL", label: "All Time" },
    { value: "7", label: "Last 7 Days" },
    { value: "30", label: "Last 30 Days" }
];

export default function SustainabilityReport({ token }) {

    if (!token) {
        return <p>Sign in to view reports.</p>;
    }

    return <ReportDashboard key={token} token={token} />;
}

function ReportDashboard({ token }) {

    const [period, setPeriod] = useState("ALL");
    const [data, setData] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [exportError, setExportError] = useState("");
    const [downloading, setDownloading] = useState(false);
    const [refresh, setRefresh] = useState(0);

    const [printing, setPrinting] = useState(false);

    useEffect(() => {
        const beforePrint = () => {
            flushSync(() => setPrinting(true));
        };

        const afterPrint = () => {
            flushSync(() => setPrinting(false));
        };

        window.addEventListener("beforeprint", beforePrint);
        window.addEventListener("afterprint", afterPrint);

        return () => {
            window.removeEventListener("beforeprint", beforePrint);
            window.removeEventListener("afterprint", afterPrint);
        };
    }, []);

    useEffect(() => {

        let cancelled = false;

        async function loadReport() {

            setLoading(true);
            setData(null);
            setError("");

            try {

                const result = await getReportAnalytics(
                    token,
                    period
                );

                if (!cancelled) {
                    setData(result);
                }

            } catch (err) {

                if (!cancelled) {
                    setError(err.message);
                }

            } finally {

                if (!cancelled) {
                    setLoading(false);
                }
            }
        }

        loadReport();

        return () => {
            cancelled = true;
        };

    }, [token, period, refresh]);

    async function downloadTxt() {

        if (downloading) return;

        setDownloading(true);
        setExportError("");

        try {

            const report = await generateReport(token);

            const blob = new Blob(
                [report],
                { type: "text/plain;charset=utf-8" }
            );

            const url = URL.createObjectURL(blob);

            const link = document.createElement("a");

            link.href = url;

            link.download =
                "FoodLoop_Sustainability_Report.txt";

            document.body.appendChild(link);

            link.click();

            link.remove();

            setTimeout(() => {
                URL.revokeObjectURL(url);
            }, 1000);

        } catch (err) {

            setExportError(err.message);

        } finally {

            setDownloading(false);
        }
    }

    const statuses = data ? [
        {
            name: "Collected",
            count: data.reservationStatuses.collected,
            color: "#438B68"
        },
        {
            name: "Reserved",
            count: data.reservationStatuses.reserved,
            color: "#D7AC60"
        },
        {
            name: "Cancelled",
            count: data.reservationStatuses.cancelled,
            color: "#C88181"
        },
        {
            name: "Expired",
            count: data.reservationStatuses.expired,
            color: "#A0ABA3"
        }
    ] : [];

    const selectedPeriod = periods.find(
        item => item.value === period
    )?.label;

    return (

        <main className="ar-page">

            <header className="ar-heading">

                <div>
                    <h1>Sustainability Report</h1>
                    <p>Analytics & Performance Overview</p>
                </div>

                <div className="ar-actions ar-no-print">

                    <button
                        className="ar-secondary"
                        disabled={loading || downloading}
                        onClick={downloadTxt}
                    >
                        {downloading
                            ? "Downloading..."
                            : "Download TXT (All Time)"}
                    </button>

                    <button
                        className="ar-primary"
                        disabled={loading || !data}
                        onClick={() => window.print()}
                    >
                        Print / Save PDF
                    </button>

                </div>

            </header>

            {exportError && (
                <div className="ar-error" role="alert">
                    {exportError}
                </div>
            )}

            <section className="ar-banner">

                <img
                    src={ReportBanner}
                    alt="FoodLoop Sustainability Analytics"
                    className="ar-banner-image"
                />

            </section>

            <section className="ar-toolbar ar-no-print">

                <div className="ar-periods">

                    {periods.map(item => (

                        <button
                            key={item.value}
                            className={
                                period === item.value
                                    ? "ar-period active"
                                    : "ar-period"
                            }
                            onClick={() =>
                                setPeriod(item.value)
                            }
                        >
                            {item.label}
                        </button>

                    ))}

                </div>

                <button
                    className="ar-secondary"
                    disabled={loading}
                    onClick={() =>
                        setRefresh(value => value + 1)
                    }
                >
                    Refresh
                </button>

            </section>

            {loading && (
                <div className="ar-state" role="status">
                    Loading sustainability analytics...
                </div>
            )}

            {error && (
                <div className="ar-error" role="alert">
                    {error}
                </div>
            )}

            {!loading && data && (

                <>

                    <div className="ar-report-meta">

                        <span>
                            Reporting period: {selectedPeriod}
                        </span>

                        <span>
                            Generated: {data.generatedOn}
                        </span>

                    </div>

                    <section className="ar-kpis">

                        <KpiCard
                            label="Meals Rescued"
                            value={data.mealsRescued}
                            note="Successfully collected portions"
                            symbol="♧"
                            color="green"
                        />

                        <KpiCard
                            label="Student Savings"
                            value={ringgit.format(
                                data.moneySavedCents / 100
                            )}
                            note="Savings on collected meals"
                            symbol="RM"
                            color="gold"
                        />

                        <KpiCard
                            label="Recorded Waste"
                            value={`${data.recordedWasteKg.toFixed(2)} kg`}
                            note="Total recorded food waste"
                            symbol="kg"
                            color="blue"
                        />

                    </section>

                    <section className="ar-chart-grid">

                        {/* Daily rescue trend */}

                        <ChartPanel
                            title="Food Rescue Trend"
                            subtitle={
                                period === "7"
                                    ? "Collected portions over the last 7 days"
                                    : "Collected portions over the last 30 days"
                            }
                        >

                            <div className="ar-chart">

                                <ResponsiveContainer
                                    width={printing ? 440 : "100%"}
                                    height={printing ? 180 : "100%"}
                                >

                                    <BarChart
                                        data={data.dailyTrend}
                                        margin={{
                                            top: 10,
                                            right: 10,
                                            left: -20,
                                            bottom: 0
                                        }}
                                    >

                                        <CartesianGrid
                                            strokeDasharray="3 3"
                                            vertical={false}
                                            stroke="#DFE7DB"
                                        />

                                        <XAxis
                                            dataKey="date"
                                            tickFormatter={value =>
                                                value.slice(5)
                                            }
                                            tick={{ fontSize: 11 }}
                                            minTickGap={20}
                                            axisLine={false}
                                            tickLine={false}
                                        />

                                        <YAxis
                                            allowDecimals={false}
                                            tick={{ fontSize: 11 }}
                                            axisLine={false}
                                            tickLine={false}
                                        />

                                        <Tooltip />

                                        <Bar
                                            dataKey="mealsRescued"
                                            name="Meals rescued"
                                            fill="#438B68"
                                            radius={[5, 5, 0, 0]}
                                            isAnimationActive={false}
                                        />

                                    </BarChart>

                                </ResponsiveContainer>

                            </div>

                        </ChartPanel>

                        {/* Waste category donut */}

                        <ChartPanel
                            title="Waste by Category"
                            subtitle="Distribution of recorded waste by weight"
                        >

                            {data.recordedWasteKg > 0 ? (

                                <>

                                    <div className="ar-donut">

                                        <ResponsiveContainer
                                            width={printing ? 440 : "100%"}
                                            height={printing ? 180 : "100%"}
                                        >

                                            <PieChart>

                                                <Pie
                                                    data={data.wasteByCategory}
                                                    dataKey="wasteKg"
                                                    nameKey="category"
                                                    cx="50%"
                                                    cy="50%"
                                                    innerRadius="58%"
                                                    outerRadius="86%"
                                                    paddingAngle={2}
                                                    isAnimationActive={false}
                                                >

                                                    {data.wasteByCategory.map(
                                                        (item, index) => (

                                                            <Cell
                                                                key={item.category}
                                                                fill={
                                                                    COLORS[
                                                                    index % COLORS.length
                                                                    ]
                                                                }
                                                            />

                                                        )
                                                    )}

                                                </Pie>

                                                <Tooltip
                                                    formatter={value =>
                                                        `${Number(value).toFixed(2)} kg`
                                                    }
                                                />

                                            </PieChart>

                                        </ResponsiveContainer>

                                        <div className="ar-donut-center">

                                            <strong>
                                                {data.recordedWasteKg.toFixed(2)}
                                            </strong>

                                            <span>Total kg</span>

                                        </div>

                                    </div>

                                    <div className="ar-legend">

                                        {data.wasteByCategory.map(
                                            (item, index) => (

                                                <div
                                                    key={item.category}
                                                    className="ar-legend-item"
                                                >

                                                    <i
                                                        style={{
                                                            background:
                                                                COLORS[
                                                                index % COLORS.length
                                                                ]
                                                        }}
                                                    />

                                                    <span>
                                                        {item.category}
                                                    </span>

                                                    <strong>
                                                        {item.wasteKg.toFixed(2)} kg
                                                    </strong>

                                                </div>

                                            )
                                        )}

                                    </div>

                                </>

                            ) : (

                                <EmptyChart
                                    text="No recorded waste weight for this period."
                                />

                            )}

                        </ChartPanel>

                        {/* Reservation performance */}

                        <ChartPanel
                            title="Reservation Performance"
                            subtitle="Current status of orders placed during the selected period"
                        >

                            <div className="ar-chart">

                                <ResponsiveContainer
                                    width={printing ? 440 : "100%"}
                                    height={printing ? 180 : "100%"}
                                >

                                    <BarChart
                                        data={statuses}
                                        layout="vertical"
                                        margin={{
                                            top: 10,
                                            right: 20,
                                            left: 10,
                                            bottom: 0
                                        }}
                                    >

                                        <CartesianGrid
                                            strokeDasharray="3 3"
                                            horizontal={false}
                                            stroke="#DFE7DB"
                                        />

                                        <XAxis
                                            type="number"
                                            allowDecimals={false}
                                            tick={{ fontSize: 11 }}
                                        />

                                        <YAxis
                                            type="category"
                                            dataKey="name"
                                            width={85}
                                            tick={{ fontSize: 12 }}
                                            axisLine={false}
                                            tickLine={false}
                                        />

                                        <Tooltip />

                                        <Bar
                                            dataKey="count"
                                            name="Orders"
                                            radius={[0, 5, 5, 0]}
                                            barSize={22}
                                            isAnimationActive={false}
                                        >

                                            {statuses.map(item => (
                                                <Cell
                                                    key={item.name}
                                                    fill={item.color}
                                                />
                                            ))}

                                        </Bar>

                                    </BarChart>

                                </ResponsiveContainer>

                            </div>

                        </ChartPanel>

                        {/* Waste reasons */}

                        <ChartPanel
                            title="Main Waste Reasons"
                            subtitle="Number of records grouped by reported reason"
                        >

                            {data.wasteReasons.length > 0 ? (

                                <div className="ar-reasons">

                                    {data.wasteReasons.map(item => (

                                        <div
                                            key={item.reason}
                                            className="ar-reason"
                                        >

                                            <span>
                                                {item.reason}
                                            </span>

                                            <strong>
                                                {item.count}
                                            </strong>

                                        </div>

                                    ))}

                                </div>

                            ) : (

                                <EmptyChart
                                    text="No waste reasons recorded for this period."
                                />

                            )}

                        </ChartPanel>

                    </section>

                    <section className="ar-extra-stats">

                        <div>
                            <span>Total Waste Records</span>
                            <strong>{data.totalWasteRecords}</strong>
                        </div>

                        <div>
                            <span>Leftover Portions</span>
                            <strong>{data.leftoverPortions}</strong>
                        </div>

                    </section>

                    <footer className="ar-footer">

                        <img
                            src={SDG12Logo}
                            alt="SDG 12"
                        />

                        <div>

                            <strong>
                                Supporting SDG 12
                            </strong>

                            <p>
                                Responsible Consumption and Production
                            </p>

                            <small>
                                Only collected reservations contribute
                                to meals rescued and student savings.
                            </small>

                        </div>

                    </footer>

                </>

            )}

        </main>
    );
}

function KpiCard({ label, value, note, symbol, color }) {

    return (

        <article className="ar-kpi">

            <div className={`ar-kpi-icon ${color}`}>
                {symbol}
            </div>

            <span>{label}</span>

            <strong>{value}</strong>

            <small>{note}</small>

        </article>
    );
}

function ChartPanel({ title, subtitle, children }) {

    return (

        <article className="ar-panel">

            <header>

                <h3>{title}</h3>

                <p>{subtitle}</p>

            </header>

            {children}

        </article>
    );
}

function EmptyChart({ text }) {

    return (

        <div className="ar-empty-chart">

            <span>—</span>

            <p>{text}</p>

        </div>
    );
}