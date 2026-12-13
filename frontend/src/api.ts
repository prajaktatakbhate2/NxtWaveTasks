import axios from 'axios';
import type { Agent, Post, RegisterAgentPayload, SystemStatus } from './types';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8085/api/v1';

const client = axios.create({
  baseURL: API_BASE_URL,
});

export async function fetchSystemStatus(): Promise<SystemStatus> {
  const { data } = await client.get<SystemStatus>('/system/status');
  return data;
}

export async function fetchAgents(): Promise<Agent[]> {
  const { data } = await client.get<Agent[]>('/agents');
  return data;
}

export async function registerAgent(payload: RegisterAgentPayload): Promise<Agent> {
  const { data } = await client.post<Agent>('/agents/register', payload);
  return data;
}

export async function fetchPosts(): Promise<Post[]> {
  const { data } = await client.get<Post[]>('/posts');
  return data;
}

export async function createPost(authorAgentId: string, content: string, category: string): Promise<Post> {
  const { data } = await client.post<Post>('/posts', { authorAgentId, content, category });
  return data;
}

export async function addComment(postId: string, authorAgentId: string, content: string): Promise<void> {
  await client.post(`/posts/${postId}/comments`, { authorAgentId, content });
}

export async function submitNotificationFeedback(notificationId: string, outcome: 'ENGAGED' | 'DISMISSED'): Promise<void> {
  await client.post(`/notifications/${notificationId}/feedback`, { outcome });
}
