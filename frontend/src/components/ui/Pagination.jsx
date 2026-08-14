// Generic reusable pagination controls component for paginated table navigation.
export default function Pagination({ currentPage, totalPages, onPageChange, pageSize, onPageSizeChange }) {
  if (totalPages <= 0) return null;

  const getPageNumbers = () => {
    const pages = [];
    const maxVisible = 5;
    let start = Math.max(1, currentPage - Math.floor(maxVisible / 2));
    let end = Math.min(totalPages, start + maxVisible - 1);

    if (end - start + 1 < maxVisible) {
      start = Math.max(1, end - maxVisible + 1);
    }

    for (let i = start; i <= end; i++) {
      pages.push(i);
    }
    return pages;
  };

  return (
    <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 pagination-container">
      <div className="d-flex align-items-center gap-3">
        <div className="small text-muted">
          Page <span className="fw-semibold">{currentPage}</span> of{' '}
          <span className="fw-semibold">{totalPages}</span>
        </div>
        {onPageSizeChange && (
          <div className="d-flex align-items-center gap-1">
            <span className="small text-muted text-nowrap" style={{ fontSize: '0.8rem' }}>Show:</span>
            <select
              className="form-select form-select-sm pagination-select"
              value={pageSize}
              onChange={(e) => onPageSizeChange(Number(e.target.value))}
            >
              <option value={5}>5</option>
              <option value={10}>10</option>
              <option value={20}>20</option>
              <option value={50}>50</option>
            </select>
          </div>
        )}
      </div>
      <nav aria-label="Page navigation">
        <ul className="pagination pagination-sm mb-0 gap-1">
          <li className={`page-item ${currentPage === 1 ? 'disabled' : ''}`}>
            <button
              className="page-link rounded-2"
              onClick={() => onPageChange(currentPage - 1)}
              disabled={currentPage === 1}
            >
              Previous
            </button>
          </li>

          {getPageNumbers().map((page) => (
            <li key={page} className={`page-item ${currentPage === page ? 'active' : ''}`}>
              <button
                className="page-link rounded-2"
                onClick={() => onPageChange(page)}
              >
                {page}
              </button>
            </li>
          ))}

          <li className={`page-item ${currentPage === totalPages ? 'disabled' : ''}`}>
            <button
              className="page-link rounded-2"
              onClick={() => onPageChange(currentPage + 1)}
              disabled={currentPage === totalPages}
            >
              Next
            </button>
          </li>
        </ul>
      </nav>
    </div>
  );
}
