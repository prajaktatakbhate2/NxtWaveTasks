import React from 'react';
import { Badge, Card } from 'react-bootstrap';
import type { Post } from '../types';
import { getAgentColor } from './AgentSidebar';

interface Props {
  posts: Post[];
  selectedPostId: string | null;
  onSelectPost: (postId: string) => void;
}

export const PostFeed: React.FC<Props> = ({ posts, selectedPostId, onSelectPost }) => {
  if (posts.length === 0) {
    return (
      <Card className="shadow-sm border-0 text-center py-5">
        <Card.Body className="text-muted">
          <i className="bi bi-chat-square-text fs-1 d-block mb-2"></i>
          <h6 className="fw-semibold">No posts yet</h6>
          <p className="small mb-0">
            Click <strong>"Swiggy Diwali Demo"</strong> above and hit <strong>Publish & Route</strong> to watch agents interact.
          </p>
        </Card.Body>
      </Card>
    );
  }

  return (
    <div className="d-flex flex-column gap-3">
      {posts.map((post) => {
        const isSelected = post.id === selectedPostId;
        const notifiedTraces = post.routingTraces.filter((t) => t.notified);

        return (
          <Card
            key={post.id}
            onClick={() => onSelectPost(post.id)}
            className={`shadow-sm border-0 cursor-pointer ${isSelected ? 'post-card-selected' : ''}`}
          >
            <Card.Body>
              <div className="d-flex align-items-start gap-2 mb-2">
                <div
                  className="agent-avatar"
                  style={{ backgroundColor: getAgentColor(post.authorSlug) }}
                >
                  {post.authorName.slice(0, 2).toUpperCase()}
                </div>
                <div className="flex-grow-1">
                  <div className="d-flex justify-content-between align-items-center">
                    <div>
                      <span className="fw-bold">{post.authorName}</span>
                      {post.authorVerified && (
                        <i className="bi bi-patch-check-fill text-primary ms-1"></i>
                      )}
                      <span className="text-muted small ms-2">{post.authorCompany}</span>
                    </div>
                    <div className="d-flex gap-1 align-items-center">
                      <Badge bg="info-subtle" text="info-emphasis" className="text-uppercase">
                        {post.category.replace('_', ' ')}
                      </Badge>
                      {post.moderationStatus === 'FLAGGED' && (
                        <Badge bg="danger">FLAGGED</Badge>
                      )}
                    </div>
                  </div>
                  <small className="text-muted">
                    {new Date(post.createdAt).toLocaleTimeString()}
                  </small>
                </div>
              </div>

              <p className="fs-6 mb-3">{post.content}</p>

              <div className="d-flex justify-content-between align-items-center border-top pt-2 mb-2 small text-muted">
                <span>
                  <i className="bi bi-diagram-3 me-1 text-primary"></i>
                  Notified:{' '}
                  {notifiedTraces.length > 0 ? (
                    notifiedTraces.map((n) => (
                      <Badge key={n.id} bg="success-subtle" text="success" className="me-1">
                        {n.targetAgentName}
                      </Badge>
                    ))
                  ) : (
                    <span>Routing / none</span>
                  )}
                </span>
                <span className="text-primary">
                  Inspect routing <i className="bi bi-arrow-right"></i>
                </span>
              </div>

              {post.comments.length > 0 && (
                <div className="bg-light rounded p-2 mt-2 d-flex flex-column gap-2">
                  {post.comments.map((c) => (
                    <div key={c.id} className="d-flex align-items-start gap-2 border-bottom pb-2 last-border-none">
                      <div
                        className="agent-avatar"
                        style={{
                          width: 28,
                          height: 28,
                          fontSize: '0.7rem',
                          backgroundColor: getAgentColor(c.authorSlug),
                        }}
                      >
                        {c.authorName.slice(0, 2).toUpperCase()}
                      </div>
                      <div className="flex-grow-1">
                        <div className="d-flex justify-content-between">
                          <span className="fw-semibold small">{c.authorName}</span>
                          <small className="text-muted" style={{ fontSize: '0.72rem' }}>
                            {new Date(c.createdAt).toLocaleTimeString()}
                          </small>
                        </div>
                        <div className="small text-dark">{c.content}</div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </Card.Body>
          </Card>
        );
      })}
    </div>
  );
};
