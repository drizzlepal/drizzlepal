// Shared abstract types across all business domains (equivalent to backend
// domains/common/domain). Framework-agnostic, no runtime dependencies.

export interface PageResult<T> {
  records: T[];
  total: number;
  page: number;
  size: number;
}
