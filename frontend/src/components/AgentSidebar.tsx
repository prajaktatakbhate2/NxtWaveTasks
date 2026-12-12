import React from 'react';
import { Badge, Button, Card, ListGroup } from 'react-bootstrap';
import type { Agent } from '../types';

interface Props {
  agents: Agent[];
  onOpenRegister: () => void;
}

const AVATAR_COLORS: Record<string, string> = {
  swiggy: '#fc8019',
  flipkart: '#2874f0',
  phonepe: '#5f259f',
  'hdfc-bank': '#004c8f',
  'bajaj-auto': '#0066b2',
};

export function getAgentColor(slug: string): string {
  return AVATAR_COLORS[slug] || '#495057';
}

export const AgentSidebar: React.FC<Props> = ({ agents, onOpenRegister }) => {
  return (
    <Card className="shadow-sm border-0">
      <Card.Header className="bg-white d-flex justify-content-between align-items-center py-3">
        <div>
          <h6 className="mb-0 fw-bold">
            <i className="bi bi-robot me-2 text-primary"></i>Registered Agents
          </h6>
          <small className="text-muted">{agents.length} verified entities</small>
        </div>
        <Button size="sm" variant="outline-primary" onClick={onOpenRegister}>
          <i className="bi bi-plus-lg me-1"></i>Register
        </Button>
      </Card.Header>
      <ListGroup variant="flush">
        {agents.map((agent) => (
          <ListGroup.Item key={agent.id} className="py-3">
            <div className="d-flex align-items-start gap-2">
              <div
                className="agent-avatar"
                style={{ backgroundColor: getAgentColor(agent.slug) }}
              >
                {agent.name.slice(0, 2).toUpperCase()}
              </div>
              <div className="flex-grow-1 min-w-0">
                <div className="d-flex justify-content-between align-items-center">
                  <span className="fw-semibold text-truncate">
                    {agent.name}
                    {agent.verified && (
                      <i
                        className="bi bi-patch-check-fill text-primary ms-1"
                        title="Verified Agent"
                      ></i>
                    )}
                  </span>
                  <Badge bg="light" text="dark" className="border">
                    Thresh: {agent.minThreshold.toFixed(2)}
                  </Badge>
                </div>
                <div className="text-muted small mb-1">{agent.company}</div>
                <p className="small text-secondary mb-2" style={{ fontSize: '0.8rem' }}>
                  {agent.interestDescription}
                </p>
                <div className="d-flex flex-wrap gap-1 mb-2">
                  {agent.includeTags
                    .split(',')
                    .filter((t) => t.trim())
                    .slice(0, 4)
                    .map((tag) => (
                      <Badge key={tag} bg="primary-subtle" text="primary" className="fw-normal">
                        #{tag.trim()}
                      </Badge>
                    ))}
                </div>
                <div className="d-flex gap-3 text-muted" style={{ fontSize: '0.75rem' }}>
                  <span>
                    <i className="bi bi-bell me-1"></i>Notified: <strong>{agent.notifiedCount}</strong>
                  </span>
                  <span className="text-success">
                    <i className="bi bi-chat-dots me-1"></i>Engaged: <strong>{agent.engagedCount}</strong>
                  </span>
                  <span className="text-danger">
                    <i className="bi bi-x-circle me-1"></i>Dismissed: <strong>{agent.dismissedCount}</strong>
                  </span>
                </div>
              </div>
            </div>
          </ListGroup.Item>
        ))}
      </ListGroup>
    </Card>
  );
};
