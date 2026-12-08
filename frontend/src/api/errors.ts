import { AxiosError } from 'axios'
import type { ApiErrorBody } from '../types'

// Our backend's GlobalExceptionHandler always returns { error, status, timestamp, ... }.
// This pulls a human-readable message out of that shape consistently across the app,
// instead of every page re-implementing its own "what does this error even look like" logic.
export function getErrorMessage(err: unknown): string {
  if (err instanceof AxiosError) {
    const body = err.response?.data as ApiErrorBody | undefined
    if (body?.fieldErrors) {
      return Object.values(body.fieldErrors).join(', ')
    }
    if (body?.error) {
      return body.error
    }
  }
  return 'Something went wrong. Please try again.'
}
