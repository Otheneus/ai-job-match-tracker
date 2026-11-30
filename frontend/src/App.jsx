import { useEffect, useState } from 'react';
import { api } from './api.js';
import AnalyzePage from './AnalyzePage.jsx';
import ApplicationsPage from './ApplicationsPage.jsx';

export default function App() {
  const [tab, setTab] = useState('analyze');
  const [llm, setLlm] = useState(null);
  // An analysis the user wants to turn into an application.
  const [draftFromAnalysis, setDraftFromAnalysis] = useState(null);

  useEffect(() => {
    api.llm().then(setLlm).catch(() => setLlm(null));
  }, []);

  function trackAnalysis(analysis) {
    setDraftFromAnalysis(analysis);
    setTab('applications');
  }

  return (
    <div className="app">
      <header>
        <h1>AI Job-Match Tracker</h1>
        <nav>
          <button className={tab === 'analyze' ? 'active' : ''} onClick={() => setTab('analyze')}>
            Analyze
          </button>
          <button className={tab === 'applications' ? 'active' : ''} onClick={() => setTab('applications')}>
            Applications
          </button>
        </nav>
        {llm && (
          <span className={`llm-badge ${llm.provider}`} title="LLM used for analysis">
            {llm.provider === 'fake' ? 'offline demo mode' : `${llm.provider} · ${llm.model}`}
          </span>
        )}
      </header>
      <main>
        {tab === 'analyze' ? (
          <AnalyzePage onTrack={trackAnalysis} />
        ) : (
          <ApplicationsPage draft={draftFromAnalysis} onDraftUsed={() => setDraftFromAnalysis(null)} />
        )}
      </main>
      <footer>
        <a href="/swagger-ui.html">API docs (Swagger)</a>
      </footer>
    </div>
  );
}
