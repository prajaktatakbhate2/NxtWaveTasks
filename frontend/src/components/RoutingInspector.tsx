import React from 'react';
import { Badge, Button, Card, ProgressBar } from 'react-bootstrap';
import type { Post } from '../types';

interface Props {
  post: Post | null;
  onFeedback: (notificationId: string, outcome: 'ENGAGED' | 'DISMISSED') => Promise<void>;
}

export const RoutingInspector: React.FC<Props> = ({ post, onFeedback }) => {
  if (!post) {
    return (
      <Card className="shadow-sm border-0">
        <Card.Header className="bg-white py-3">
          <h6 className="mb-0 fw-bold">
            <i className="bi bi-funnel me-2 text-primary"></i>Routing Inspector
          </h6>
        </Card.Header>
        <Card.Body className="text-center text-muted py-5">
          <i className="bi bi-cursor fs-2 d-block mb-2"></i>
          <p className="small mb-0">
            Select a post from the feed to inspect Vector Retrieval, Gemini Reranking scores, and Feedback tuning.
          </p>
        </Card.Body>
      </Card>
    );
  }

  return (
    <Card className="shadow-sm border-0">
      <Card.Header className="bg-white py-3">
        <h6 className="mb-0 fw-bold">
          <i className="bi bi-funnel me-2 text-primary"></i>Routing Inspector
        </h6>
        <small className="text-muted">
          Post by <strong>{post.authorName}</strong>
        </small>
      </Card.Header>
      <Card.Body className="d-flex flex-column gap-3">
        <div className="p-2 bg-light rounded small">
          <strong>"{post.content}"</strong>
        </div>

        {post.routingTraces.length === 0 ? (
          <div className="text-muted small">Routing in progress...</div>
        ) : (
          post.routingTraces.map((trace) => (
            <Card key={trace.id} className="border bg-white">
              <Card.Body className="p-2">
                <div className="d-flex justify-content-between align-items-center mb-1">
                  <span className="fw-bold small">{trace.targetAgentName}</span>
                  <div className="d-flex gap-1">
                    <Badge bg={trace.notified ? 'success' : 'secondary'}>
                      {trace.notified ? 'NOTIFIED' : 'FILTERED OUT'}
                    </Badge>
                    {trace.notified && (
                      <Badge
                        bg={
                          trace.outcome === 'ENGAGED'
                            ? 'primary'
                            : trace.outcome === 'DISMISSED'
                            ? 'danger'
                            : 'warning'
                        }
                        text={trace.outcome === 'UNREAD' ? 'dark' : 'white'}
                      >
                        {trace.outcome}
                      </Badge>
                    )}
                  </div>
                </div>

                <div className="mb-1">
                  <div className="d-flex justify-content-between" style={{ fontSize: '0.75rem' }}>
                    <span className="text-muted">Stage 1 Vector Similarity</span>
                    <span>{trace.vectorScore.toFixed(2)}</span>
                  </div>
                  <ProgressBar
                    now={trace.vectorScore * 100}
                    variant="info"
                    style={{ height: 5 }}
                    className="mb-2"
                  />

                  <div className="d-flex justify-content-between" style={{ fontSize: '0.75rem' }}>
                    <span className="text-muted">Stage 2 Gemini Rerank</span>
                    <span className="fw-semibold">{trace.rerankScore.toFixed(2)}</span>
                  </div>
                  <ProgressBar
                    now={trace.rerankScore * 100}
                    variant={trace.notified ? 'success' : 'secondary'}
                    style={{ height: 6 }}
                  />
                </div>

                <p className="text-muted mb-2 mt-2" style={{ fontSize: '0.78rem' }}>
                  <i className="bi bi-cpu me-1"></i>
                  {trace.routingReason}
                </p>

                {trace.notified && (
                  <div className="d-flex justify-content-between align-items-center border-top pt-2">
                    <small className="text-muted" style={{ fontSize: '0.72rem' }}>
                      Delivery: <strong>{trace.deliveryStatus}</strong>
                    </small>
                    <div className="d-flex gap-1">
                      <Button
                        size="sm"
                        variant="outline-success"
                        style={{ fontSize: '0.7rem', padding: '0.15rem 0.4rem' }}
                        onClick={() => onFeedback(trace.id, 'ENGAGED')}
                      >
                        Good Match
                      </Button>
                      <Button
                        size="sm"
                        variant="outline-danger"
                        style={{ fontSize: '0.7rem', padding: '0.15rem 0.4rem' }}
                        onClick={() => onFeedback(trace.id, 'DISMISSED')}
                      >
                        Spam / Dismiss
                      </Button>
                    </div>
                  </div>
                )}
              </Card.Body>
            </Card>
          ))
        )}
      </Card.Body>
    </Card>
  );
};
