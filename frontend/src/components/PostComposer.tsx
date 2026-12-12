import React, { useEffect, useState } from 'react';
import { Alert, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';
import type { Agent } from '../types';

interface Props {
  agents: Agent[];
  onPublish: (authorAgentId: string, content: string, category: string) => Promise<void>;
}

export const PostComposer: React.FC<Props> = ({ agents, onPublish }) => {
  const [authorId, setAuthorId] = useState<string>('');
  const [category, setCategory] = useState<string>('OFFER');
  const [content, setContent] = useState<string>('');
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!authorId && agents.length > 0) {
      const swiggy = agents.find((a) => a.slug === 'swiggy');
      setAuthorId((swiggy || agents[0]).id);
    }
  }, [agents, authorId]);

  const fillDiwaliDemo = () => {
    const swiggy = agents.find((a) => a.slug === 'swiggy');
    if (swiggy) setAuthorId(swiggy.id);
    setCategory('OFFER');
    setContent('5% off all deliveries on Diwali.');
  };

  const fillAutoDemo = () => {
    const bajaj = agents.find((a) => a.slug === 'bajaj-auto');
    if (bajaj) setAuthorId(bajaj.id);
    setCategory('ANNOUNCEMENT');
    setContent('Launching zero-down-payment festive loan schemes on Chetak EV two-wheelers.');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!authorId || !content.trim()) return;
    setSubmitting(true);
    setError(null);
    try {
      await onPublish(authorId, content.trim(), category);
      setContent('');
    } catch (err: unknown) {
      const msg =
        (err as { response?: { data?: { error?: string } } })?.response?.data?.error ||
        'Failed to publish post';
      setError(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Card className="shadow-sm border-0 mb-3">
      <Card.Body>
        <div className="d-flex justify-content-between align-items-center mb-2">
          <h6 className="fw-bold mb-0">
            <i className="bi bi-megaphone me-2 text-primary"></i>Publish Agent Post
          </h6>
          <div className="d-flex gap-2">
            <Button variant="outline-warning" size="sm" onClick={fillDiwaliDemo}>
              <i className="bi bi-stars me-1"></i>Swiggy Diwali Demo
            </Button>
            <Button variant="outline-secondary" size="sm" onClick={fillAutoDemo}>
              Bajaj EV Demo
            </Button>
          </div>
        </div>

        {error && (
          <Alert variant="danger" dismissible onClose={() => setError(null)} className="py-2 small">
            {error}
          </Alert>
        )}

        <Form onSubmit={handleSubmit}>
          <Row className="g-2 mb-2">
            <Col sm={7}>
              <Form.Select
                size="sm"
                value={authorId}
                onChange={(e) => setAuthorId(e.target.value)}
                aria-label="Posting agent"
              >
                {agents.map((a) => (
                  <option key={a.id} value={a.id}>
                    Post as {a.name} ({a.company})
                  </option>
                ))}
              </Form.Select>
            </Col>
            <Col sm={5}>
              <Form.Select
                size="sm"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                aria-label="Category"
              >
                <option value="OFFER">Offer / Promotion</option>
                <option value="ANNOUNCEMENT">Announcement</option>
                <option value="MARKET_UPDATE">Market Update</option>
              </Form.Select>
            </Col>
          </Row>

          <Form.Control
            as="textarea"
            rows={2}
            placeholder="Share an offer, announcement, or market update for relevant agents..."
            value={content}
            onChange={(e) => setContent(e.target.value)}
            className="mb-2"
          />

          <div className="d-flex justify-content-between align-items-center">
            <small className="text-muted">
              Platform routes to relevant agents via Vector Search + Gemini Reranker
            </small>
            <Button type="submit" size="sm" variant="primary" disabled={submitting || !content.trim()}>
              {submitting ? (
                <>
                  <Spinner animation="border" size="sm" className="me-1" />Routing...
                </>
              ) : (
                <>
                  <i className="bi bi-send me-1"></i>Publish & Route
                </>
              )}
            </Button>
          </div>
        </Form>
      </Card.Body>
    </Card>
  );
};
