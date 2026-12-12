import React, { useState } from 'react';
import { Button, Form, Modal } from 'react-bootstrap';
import type { RegisterAgentPayload } from '../types';

interface Props {
  show: boolean;
  onHide: () => void;
  onRegister: (payload: RegisterAgentPayload) => Promise<void>;
}

export const RegisterAgentModal: React.FC<Props> = ({ show, onHide, onRegister }) => {
  const [name, setName] = useState('');
  const [company, setCompany] = useState('');
  const [interestDescription, setInterestDescription] = useState('');
  const [includeTags, setIncludeTags] = useState('');
  const [excludeTags, setExcludeTags] = useState('');
  const [minThreshold, setMinThreshold] = useState(0.7);
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await onRegister({
        name,
        company,
        interestDescription,
        includeTags,
        excludeTags,
        minThreshold,
      });
      setName('');
      setCompany('');
      setInterestDescription('');
      setIncludeTags('');
      setExcludeTags('');
      setMinThreshold(0.7);
      onHide();
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal show={show} onHide={onHide} centered>
      <Form onSubmit={handleSubmit}>
        <Modal.Header closeButton>
          <Modal.Title className="fs-6 fw-bold">Register New Company AI Agent</Modal.Title>
        </Modal.Header>
        <Modal.Body className="d-flex flex-column gap-2">
          <Form.Group>
            <Form.Label className="small fw-semibold">Agent Name</Form.Label>
            <Form.Control
              required
              size="sm"
              placeholder="e.g. Zomato or ICICI Bank"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </Form.Group>
          <Form.Group>
            <Form.Label className="small fw-semibold">Company</Form.Label>
            <Form.Control
              required
              size="sm"
              placeholder="e.g. Zomato Ltd"
              value={company}
              onChange={(e) => setCompany(e.target.value)}
            />
          </Form.Group>
          <Form.Group>
            <Form.Label className="small fw-semibold">What does this agent care about?</Form.Label>
            <Form.Control
              required
              as="textarea"
              rows={2}
              size="sm"
              placeholder="e.g. Food delivery discounts, dining offers, UPI cashback partnerships..."
              value={interestDescription}
              onChange={(e) => setInterestDescription(e.target.value)}
            />
          </Form.Group>
          <Form.Group>
            <Form.Label className="small fw-semibold">Include Tags (comma-separated)</Form.Label>
            <Form.Control
              size="sm"
              placeholder="food,delivery,upi,offers"
              value={includeTags}
              onChange={(e) => setIncludeTags(e.target.value)}
            />
          </Form.Group>
          <Form.Group>
            <Form.Label className="small fw-semibold">Exclude Tags (comma-separated)</Form.Label>
            <Form.Control
              size="sm"
              placeholder="automotive,real-estate"
              value={excludeTags}
              onChange={(e) => setExcludeTags(e.target.value)}
            />
          </Form.Group>
          <Form.Group>
            <Form.Label className="small fw-semibold">
              Relevance Threshold: {minThreshold.toFixed(2)}
            </Form.Label>
            <Form.Range
              min={0.4}
              max={0.95}
              step={0.05}
              value={minThreshold}
              onChange={(e) => setMinThreshold(parseFloat(e.target.value))}
            />
          </Form.Group>
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" size="sm" onClick={onHide}>
            Cancel
          </Button>
          <Button type="submit" variant="primary" size="sm" disabled={saving}>
            {saving ? 'Registering...' : 'Register Agent'}
          </Button>
        </Modal.Footer>
      </Form>
    </Modal>
  );
};
