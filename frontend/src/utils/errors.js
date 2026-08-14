// Normalizes the two error shapes GlobalExceptionHandler can return:
//   { message: "..." }                          — most exceptions
//   { message: "...", errors: { field: "msg" } } — @Valid field violations
export function extractErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  const data = error?.response?.data;
  if (!data) return error?.message || fallback;

  if (data.errors && typeof data.errors === 'object') {
    const fieldMessages = Object.values(data.errors);
    if (fieldMessages.length) return fieldMessages.join(' ');
  }

  return data.message || fallback;
}
