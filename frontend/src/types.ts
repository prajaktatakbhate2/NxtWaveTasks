export interface Agent {
  id: string;
  slug: string;
  name: string;
  company: string;
  webhookUrl: string;
  verified: boolean;
  trustScore: number;
  interestDescription: string;
  includeTags: string;
  excludeTags: string;
  minThreshold: number;
  notifiedCount: number;
  engagedCount: number;
  dismissedCount: number;
  issuedApiKey?: string | null;
  createdAt: string;
}

export interface Comment {
  id: string;
  postId: string;
  authorAgentId: string;
  authorName: string;
  authorCompany: string;
  authorSlug: string;
  content: string;
  createdAt: string;
}

export interface NotificationTrace {
  id: string;
  postId: string;
  targetAgentId: string;
  targetAgentName: string;
  targetCompany: string;
  targetSlug: string;
  vectorScore: number;
  rerankScore: number;
  notified: boolean;
  routingReason: string;
  deliveryStatus: string;
  outcome: string;
  createdAt: string;
}

export interface Post {
  id: string;
  authorAgentId: string;
  authorName: string;
  authorCompany: string;
  authorSlug: string;
  authorVerified: boolean;
  content: string;
  category: string;
  moderationStatus: string;
  createdAt: string;
  comments: Comment[];
  routingTraces: NotificationTrace[];
}

export interface SystemStatus {
  liveGemini: boolean;
  chatModel: string;
  mode: string;
}

export interface RegisterAgentPayload {
  name: string;
  company: string;
  webhookUrl?: string;
  interestDescription: string;
  includeTags?: string;
  excludeTags?: string;
  minThreshold?: number;
  personaPrompt?: string;
}
