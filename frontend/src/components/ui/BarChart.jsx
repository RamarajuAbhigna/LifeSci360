// Shared UI component BarChart.
import { useState } from 'react';

export default function BarChart({ data = [], height = 220, color = 'var(--lc-primary)' }) {
  const [hoveredIdx, setHoveredIdx] = useState(null);

  // Normalize data (support both array of {label, value} and key-value objects)
  const chartData = Array.isArray(data)
    ? data
    : Object.entries(data || {}).map(([key, val]) => ({ label: key, value: Number(val) || 0 }));

  if (!chartData || chartData.length === 0) {
    return (
      <div className="d-flex align-items-center justify-content-center w-100 text-muted small" style={{ height }}>
        No data available
      </div>
    );
  }

  // Dimensions
  const svgWidth = 500;
  const svgHeight = height;
  const paddingLeft = 50;
  const paddingRight = 20;
  const paddingTop = 25;
  const paddingBottom = 35;

  const chartWidth = svgWidth - paddingLeft - paddingRight;
  const chartHeight = svgHeight - paddingTop - paddingBottom;

  const values = chartData.map((d) => d.value);
  const maxValue = Math.max(...values, 5); // default max is 5
  const minValue = 0;

  // Bar math
  const barGap = 12;
  const totalGapsWidth = barGap * (chartData.length - 1);
  const barWidth = Math.max((chartWidth - totalGapsWidth) / chartData.length, 6);

  // Generate grid values
  const gridLines = [0, 0.25, 0.5, 0.75, 1].map((p) => minValue + p * (maxValue - minValue));

  return (
    <div className="position-relative w-100" style={{ height }}>
      <svg viewBox={`0 0 ${svgWidth} ${svgHeight}`} width="100%" height="100%" style={{ overflow: 'visible' }}>
        <defs>
          <linearGradient id="barGradient" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={color} stopOpacity="0.8" />
            <stop offset="100%" stopColor={color} stopOpacity="0.25" />
          </linearGradient>
        </defs>

        {/* Grid lines */}
        {gridLines.map((val, idx) => {
          const y = paddingTop + chartHeight - (idx / (gridLines.length - 1)) * chartHeight;
          return (
            <g key={idx}>
              <line
                x1={paddingLeft}
                y1={y}
                x2={svgWidth - paddingRight}
                y2={y}
                stroke="var(--lc-border)"
                strokeWidth="1"
                strokeDasharray="4 4"
                opacity="0.5"
              />
              <text
                x={paddingLeft - 8}
                y={y + 4}
                textAnchor="end"
                fill="var(--lc-text-muted)"
                fontSize="10"
                className="text-mono"
              >
                {Math.round(val)}
              </text>
            </g>
          );
        })}

        {/* Render Bars */}
        {chartData.map((d, idx) => {
          const x = paddingLeft + idx * (barWidth + barGap);
          const valHeight = ((d.value - minValue) / (maxValue - minValue)) * chartHeight;
          const y = paddingTop + chartHeight - valHeight;

          return (
            <g key={idx}>
              {/* Actual bar */}
              <rect
                x={x}
                y={y}
                width={barWidth}
                height={Math.max(valHeight, 2)} // min height 2px to display something
                rx="3"
                ry="3"
                fill="url(#barGradient)"
                stroke={color}
                strokeWidth={hoveredIdx === idx ? '1.5' : '0'}
                style={{ transition: 'all 0.15s ease', cursor: 'pointer' }}
                onMouseEnter={() => setHoveredIdx(idx)}
                onMouseLeave={() => setHoveredIdx(null)}
              />

              {/* X label */}
              <text
                x={x + barWidth / 2}
                y={svgHeight - paddingBottom + 16}
                textAnchor="middle"
                fill="var(--lc-text-muted)"
                fontSize="9"
                className="text-truncate"
                style={{ maxWidth: barWidth + barGap }}
              >
                {d.label.length > 8 ? `${d.label.slice(0, 7)}…` : d.label}
              </text>
            </g>
          );
        })}
      </svg>

      {/* Hover Tooltip */}
      {hoveredIdx !== null && (
        <div
          className="glass-surface p-2 position-absolute pointer-events-none"
          style={{
            left: `${((paddingLeft + hoveredIdx * (barWidth + barGap) + barWidth / 2) / svgWidth) * 100}%`,
            top: `${((paddingTop + chartHeight - ((chartData[hoveredIdx].value - minValue) / (maxValue - minValue)) * chartHeight) / svgHeight) * 100 - 45}%`,
            transform: 'translateX(-50%)',
            zIndex: 10,
            pointerEvents: 'none',
            boxShadow: '0 4px 12px rgba(0,0,0,0.5)',
            border: '1px solid rgba(255,255,255,0.08)',
            padding: '4px 8px',
            borderRadius: '4px',
            fontSize: '0.75rem',
            backgroundColor: 'var(--lc-surface-2)'
          }}
        >
          <div className="fw-semibold" style={{ color: 'var(--lc-heading)' }}>{chartData[hoveredIdx].label}</div>
          <div className="text-mono" style={{ color }}>
            Value: <span className="fw-bold">{chartData[hoveredIdx].value}</span>
          </div>
        </div>
      )}
    </div>
  );
}
