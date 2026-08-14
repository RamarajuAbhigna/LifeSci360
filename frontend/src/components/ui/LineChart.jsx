// Shared UI component LineChart.
import { useState } from 'react';

export default function LineChart({ data = [], xKey = 'month', yKey = 'value', height = 220, color = 'var(--lc-primary)' }) {
  const [hoveredIdx, setHoveredIdx] = useState(null);

  if (!data || data.length === 0) {
    return (
      <div className="d-flex align-items-center justify-content-center w-100 text-muted small" style={{ height }}>
        No data available
      </div>
    );
  }

  // Dimensions
  const svgWidth = 500;
  const svgHeight = height;
  const paddingLeft = 45;
  const paddingRight = 20;
  const paddingTop = 25;
  const paddingBottom = 35;

  const chartWidth = svgWidth - paddingLeft - paddingRight;
  const chartHeight = svgHeight - paddingTop - paddingBottom;

  // Extract Y values
  const yValues = data.map((d) => Number(d[yKey]) || 0);
  const maxY = Math.max(...yValues, 10); // default max Y is 10 to avoid division by 0
  const minY = 0;

  // Coordinates helper
  const getCoordinates = (index, value) => {
    const x = paddingLeft + (index / (data.length - 1)) * chartWidth;
    const y = paddingTop + chartHeight - ((value - minY) / (maxY - minY)) * chartHeight;
    return { x, y };
  };

  // Generate path coordinates
  const points = data.map((d, idx) => getCoordinates(idx, Number(d[yKey]) || 0));

  // Build path "d" attribute
  let pathD = '';
  let areaD = '';
  if (points.length > 0) {
    pathD = `M ${points[0].x} ${points[0].y} ` + points.slice(1).map((p) => `L ${p.x} ${p.y}`).join(' ');
    areaD = `${pathD} L ${points[points.length - 1].x} ${paddingTop + chartHeight} L ${points[0].x} ${paddingTop + chartHeight} Z`;
  }

  // Generate grid values (4 intervals)
  const gridLines = [0, 0.25, 0.5, 0.75, 1].map((p) => minY + p * (maxY - minY));

  return (
    <div className="position-relative w-100" style={{ height }}>
      <svg viewBox={`0 0 ${svgWidth} ${svgHeight}`} width="100%" height="100%" style={{ overflow: 'visible' }}>
        <defs>
          <linearGradient id="chartGradient" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={color} stopOpacity="0.25" />
            <stop offset="100%" stopColor={color} stopOpacity="0.0" />
          </linearGradient>
        </defs>

        {/* Grid Lines & Y Labels */}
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

        {/* X Labels */}
        {data.map((d, idx) => {
          const { x } = getCoordinates(idx, 0);
          return (
            <text
              key={idx}
              x={x}
              y={svgHeight - paddingBottom + 18}
              textAnchor="middle"
              fill="var(--lc-text-muted)"
              fontSize="10"
              className="text-mono"
            >
              {d[xKey]}
            </text>
          );
        })}

        {/* Shaded Area */}
        {areaD && <path d={areaD} fill="url(#chartGradient)" />}

        {/* Path Line */}
        {pathD && (
          <path
            d={pathD}
            fill="none"
            stroke={color}
            strokeWidth="2.5"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        )}

        {/* Data Interactive Circles */}
        {points.map((p, idx) => (
          <g key={idx}>
            {/* Invisible larger hover target */}
            <circle
              cx={p.x}
              cy={p.y}
              r="12"
              fill="transparent"
              style={{ cursor: 'pointer' }}
              onMouseEnter={() => setHoveredIdx(idx)}
              onMouseLeave={() => setHoveredIdx(null)}
            />
            {/* Displayed point dot */}
            <circle
              cx={p.x}
              cy={p.y}
              r={hoveredIdx === idx ? 6 : 4}
              fill="var(--lc-surface-1)"
              stroke={color}
              strokeWidth="2"
              style={{ pointerEvents: 'none', transition: 'all 0.15s ease' }}
            />
          </g>
        ))}
      </svg>

      {/* Floating Tooltip Div */}
      {hoveredIdx !== null && (
        <div
          className="glass-surface p-2 position-absolute pointer-events-none"
          style={{
            left: `${(points[hoveredIdx].x / svgWidth) * 100}%`,
            top: `${(points[hoveredIdx].y / svgHeight) * 100 - 45}%`,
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
          <div className="fw-semibold" style={{ color: 'var(--lc-heading)' }}>{data[hoveredIdx][xKey]}</div>
          <div className="text-mono" style={{ color }}>
            {yKey.toUpperCase()}: <span className="fw-bold">{data[hoveredIdx][yKey]}</span>
          </div>
        </div>
      )}
    </div>
  );
}
