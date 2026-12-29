-- Perfetto Trace Processor. Run against a trace of one cold start.
-- Time units are milliseconds. DEX wall time includes scheduling delays.
WITH app AS (
    SELECT s.ts, s.dur, s.name, t.utid
    FROM slice s
    JOIN thread_track tt ON s.track_id = tt.id
    JOIN thread t ON t.utid = tt.utid
    JOIN process p ON p.upid = t.upid
    WHERE p.name = 'io.github.jack01930.dayloop.dev'
      AND t.tid = p.pid AND s.dur >= 0
), dex AS (
    SELECT * FROM app WHERE name GLOB 'Mapped=* Extracted=*'
), cpu AS (
    SELECT SUM(MIN(d.ts + d.dur, r.ts + r.dur) - MAX(d.ts, r.ts)) AS running_ns
    FROM dex d JOIN sched r ON r.utid = d.utid
      AND r.ts < d.ts + d.dur AND r.ts + r.dur > d.ts AND r.dur > 0
)
SELECT
    (SELECT COUNT(*) FROM dex) AS dex_count,
    (SELECT COUNT(*) FROM dex WHERE name = 'Mapped=true Extracted=false') AS mapped,
    ROUND((SELECT SUM(dur) FROM dex) / 1e6, 1) AS dex_ms,
    ROUND((SELECT running_ns FROM cpu) / 1e6, 1) AS dex_cpu_ms,
    ROUND(MAX(CASE WHEN name = 'bindApplication' THEN dur END) / 1e6, 1) AS bind_ms,
    ROUND(MAX(CASE WHEN name = 'activityStart' THEN dur END) / 1e6, 1) AS activity_ms,
    ROUND((SELECT dur FROM app WHERE name = 'traversal' ORDER BY ts LIMIT 1) / 1e6, 1) AS traversal_ms,
    COUNT(*) FILTER (WHERE name GLOB 'deliverInputEvent *') AS input_events
FROM app;
