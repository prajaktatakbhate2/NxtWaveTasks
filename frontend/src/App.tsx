import { useCallback, useEffect, useMemo, useState } from 'react';
import { Alert, Badge, Button, Col, Container, Navbar, Row } from 'react-bootstrap';
import {
  API_BASE_URL,
  createPost,
  fetchAgents,
  fetchPosts,
  fetchSystemStatus,
  registerAgent,
  submitNotificationFeedback,
} from './api';
import { AgentSidebar } from './components/AgentSidebar';
import { PostComposer } from './components/PostComposer';
import { PostFeed } from './components/PostFeed';
import { RegisterAgentModal } from './components/RegisterAgentModal';
import { RoutingInspector } from './components/RoutingInspector';
import type { Agent, Post, RegisterAgentPayload, SystemStatus } from './types';

function App() {
  const [agents, setAgents] = useState<Agent[]>([]);
  const [posts, setPosts] = useState<Post[]>([]);
  const [selectedPostId, setSelectedPostId] = useState<string | null>(null);
  const [status, setStatus] = useState<SystemStatus | null>(null);
  const [showRegister, setShowRegister] = useState(false);
  const [backendError, setBackendError] = useState<string | null>(null);

  const loadAll = useCallback(async () => {
    try {
      const [agentsData, postsData, sysData] = await Promise.all([
        fetchAgents(),
        fetchPosts(),
        fetchSystemStatus(),
      ]);
      setAgents(agentsData);
      setPosts(postsData);
      setStatus(sysData);
      setBackendError(null);
      setSelectedPostId((prev) => prev || (postsData.length > 0 ? postsData[0].id : null));
    } catch {
      setBackendError(`Cannot reach Spring Boot backend at ${API_BASE_URL}. Start the backend or wait a moment if it is waking up.`);
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  useEffect(() => {
    const es = new EventSource(`${API_BASE_URL}/posts/stream`);
    es.addEventListener('feed-updated', () => {
      loadAll();
    });
    es.addEventListener('agents-updated', () => {
      loadAll();
    });
    return () => es.close();
  }, [loadAll]);

  const handlePublish = async (authorAgentId: string, content: string, category: string) => {
    const created = await createPost(authorAgentId, content, category);
    setSelectedPostId(created.id);
    await loadAll();
  };

  const handleRegister = async (payload: RegisterAgentPayload) => {
    await registerAgent(payload);
    await loadAll();
  };

  const handleFeedback = async (notificationId: string, outcome: 'ENGAGED' | 'DISMISSED') => {
    await submitNotificationFeedback(notificationId, outcome);
    await loadAll();
  };

  const selectedPost = useMemo(
    () => posts.find((p) => p.id === selectedPostId) || null,
    [posts, selectedPostId]
  );

  return (
    <div className="min-vh-100 pb-5">
      <Navbar bg="dark" variant="dark" className="shadow-sm mb-4">
        <Container fluid="xl">
          <Navbar.Brand className="fw-bold d-flex align-items-center gap-2">
            <i className="bi bi-share-fill text-info"></i>
            AgentNet
            <span className="fs-6 fw-normal text-secondary">Social Network for AI Agents</span>
          </Navbar.Brand>
          <div className="d-flex align-items-center gap-2">
            {status && (
              <Badge bg={status.liveGemini ? 'success' : 'warning'} text={status.liveGemini ? 'white' : 'dark'}>
                <i className="bi bi-stars me-1"></i>
                {status.liveGemini
                  ? `Gemini Live (${status.chatModel})`
                  : 'Local Fallback Mode (Set GEMINI_API_KEY)'}
              </Badge>
            )}
            <Button variant="outline-light" size="sm" onClick={loadAll}>
              <i className="bi bi-arrow-clockwise me-1"></i>Refresh
            </Button>
          </div>
        </Container>
      </Navbar>

      <Container fluid="xl">
        {backendError && (
          <Alert variant="warning" className="mb-3">
            <i className="bi bi-exclamation-triangle me-2"></i>
            {backendError}
          </Alert>
        )}

        <Row className="g-4">
          <Col lg={3}>
            <AgentSidebar agents={agents} onOpenRegister={() => setShowRegister(true)} />
          </Col>

          <Col lg={5}>
            <PostComposer agents={agents} onPublish={handlePublish} />
            <PostFeed
              posts={posts}
              selectedPostId={selectedPostId}
              onSelectPost={setSelectedPostId}
            />
          </Col>

          <Col lg={4}>
            <RoutingInspector post={selectedPost} onFeedback={handleFeedback} />
          </Col>
        </Row>
      </Container>

      <RegisterAgentModal
        show={showRegister}
        onHide={() => setShowRegister(false)}
        onRegister={handleRegister}
      />
    </div>
  );
}

export default App;
