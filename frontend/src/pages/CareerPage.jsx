import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import SectionCard from '../components/SectionCard'
import { ErrorMessage } from '../components/Message'
import ResumeAnalysis from '../components/ResumeAnalysis'
import { api, getErrorMessage } from '../lib/api'

export default function CareerPage() {
  const [params] = useSearchParams()
  const [question, setQuestion] = useState('')
  const [previousQuestion, setPreviousQuestion] = useState('')
  const [answer, setAnswer] = useState(null)
  const [careerError, setCareerError] = useState('')
  const [asking, setAsking] = useState(false)
  const [jobId, setJobId] = useState(() => params.get('jobId') || '')
  const [experienceLevel, setExperienceLevel] = useState('Entry level')
  const [preparation, setPreparation] = useState(null)
  const [interviewError, setInterviewError] = useState('')
  const [preparing, setPreparing] = useState(false)

  async function ask(event) {
    event.preventDefault()
    const current = question.trim()
    if (!current) return
    setCareerError('')
    setAsking(true)
    try {
      const { data } = await api.post('/api/jobs/ai/career', { question: current, previousQuestion }, { timeout: 45000 })
      setAnswer(data)
      setPreviousQuestion(current)
    } catch (err) {
      setCareerError(getErrorMessage(err))
    } finally {
      setAsking(false)
    }
  }

  async function prepare(event) {
    event.preventDefault()
    setInterviewError('')
    setPreparing(true)
    try {
      const { data } = await api.post(`/api/jobs/ai/interview/${jobId}`, { experienceLevel }, { timeout: 25000 })
      setPreparation(data)
    } catch (err) {
      setInterviewError(getErrorMessage(err))
    } finally {
      setPreparing(false)
    }
  }

  return (
    <div className="space-y-6">
      <SectionCard page title="Career assistant">
        <ErrorMessage text={careerError} />
        <form className="grid gap-3" onSubmit={ask}>
          <label>
            <span className="field-label">Ask about open jobs or skills to build</span>
            <textarea className="input" required maxLength={280} rows={3} value={question}
              onChange={(event) => setQuestion(event.target.value)} />
          </label>
          <button className="btn btn-primary w-fit" disabled={asking || !question.trim()}>
            {asking ? 'Searching listings…' : 'Ask assistant'}
          </button>
        </form>
        {answer ? (
          <div className="item-card mt-4" role="status">
            <p className="whitespace-pre-wrap">{answer.answer}</p>
            {answer.sources.length ? (
              <ul className="mt-3 space-y-2 text-sm">
                {answer.sources.map((source) => (
                  <li key={source.id}>
                    <Link className="font-semibold text-indigo-600 hover:underline" to={`/jobs?jobId=${source.id}`}>
                      {source.title}
                    </Link>
                    {source.location ? ` · ${source.location}` : ''}
                  </li>
                ))}
              </ul>
            ) : null}
          </div>
        ) : null}
      </SectionCard>
      <SectionCard id="interview-prep" title="Interview preparation">
        <ErrorMessage text={interviewError} />
        <form className="grid items-end gap-3 sm:grid-cols-[1fr_1fr_auto]" onSubmit={prepare}>
          <label>
            <span className="field-label">Job ID</span>
            <input className="input" type="number" min="1" required value={jobId}
              onChange={(event) => setJobId(event.target.value)} />
          </label>
          <label>
            <span className="field-label">Experience level</span>
            <select className="input" value={experienceLevel} onChange={(event) => setExperienceLevel(event.target.value)}>
              <option>Entry level</option>
              <option>Mid-level</option>
              <option>Senior</option>
            </select>
          </label>
          <button className="btn btn-primary" disabled={preparing || !jobId}>
            {preparing ? 'Preparing questions…' : 'Get practice questions'}
          </button>
        </form>
        {preparation ? (
          <div className="mt-4 grid gap-3" role="status">
            {Object.entries({ technical: 'Technical', behavioral: 'Behavioral', scenario: 'Scenario' }).map(([key, label]) => (
              <article className="item-card" key={key}>
                <h3 className="font-semibold">{label}</h3>
                <p className="mt-1">{preparation[key].question}</p>
                <p className="mt-1 text-sm text-slate-600">{preparation[key].answerOutline}</p>
              </article>
            ))}
            <p className="field-hint">{preparation.tip}</p>
          </div>
        ) : null}
      </SectionCard>
      <ResumeAnalysis />
    </div>
  )
}
