import axios from 'axios';

export const http = axios.create({ baseURL: '/api', timeout: 8000 });

http.interceptors.request.use((config) => {
  const opId = localStorage.getItem('operatorId') || '1';
  config.headers['X-Operator-Id'] = opId;
  return config;
});

export interface IssueItem {
  id: number;
  issueNo: string;
  customerId: number;
  title: string;
  description: string;
  category: 'BUG' | 'CONSULT' | 'PERFORMANCE' | 'REQUIREMENT' | 'DEPLOYMENT';
  severity: 'P0' | 'P1' | 'P2' | 'P3';
  status: 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED';
  assigneeId: number | null;
  version: number;
  resolvedAt?: string;
  closedAt?: string;
  createdAt: string;
}

export const issueApi = {
  page: (params: Record<string, unknown>) => http.get('/issues', { params }),
  detail: (id: number) => http.get(`/issues/${id}`),
  create: (data: Partial<IssueItem>) => http.post('/issues', data),
  changeStatus: (id: number, data: { targetStatus: string; version: number; assigneeId?: number; comment?: string }) =>
    http.patch(`/issues/${id}/status`, data),
  assign: (id: number, data: { assigneeId: number; version: number; comment?: string }) =>
    http.patch(`/issues/${id}/assignee`, data),
  records: (id: number) => http.get(`/issues/${id}/records`),
  addRecord: (id: number, content: string) => http.post(`/issues/${id}/records`, { content }),
  stats: (params?: { customerId?: number; assigneeId?: number }) => http.get('/issues/stats', { params }),
};
