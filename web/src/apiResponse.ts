export const requireSuccessfulResponse = <Result extends { status: number }>(result: Result): Result => {
  if (result.status < 200 || result.status >= 300) {
    throw new Error(`API request failed with status ${result.status}`)
  }
  return result
}
