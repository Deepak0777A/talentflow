import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ErrorMessage } from './Message'
import SectionCard from './SectionCard'
import { api, getErrorMessage } from '../lib/api'

export default function JobMatches({ draftSkills }) {
  const [skills, setSkills] = useState('')
  const [years, setYears] = useState('')
  const [useGemini, setUseGemini] = useState(false)
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [matching, setMatching] = useState(false)

  async function match(event) {
    event.preventDefault()
    const entries = skills.split(/[,\n]+/).map((skill) => skill.trim()).filter(Boolean)
    setError('')
    if (!entries.length || entries.length > 30 || entries.some((skill) => skill.length > 80)) {
      setError('Enter 1 to 30 skills, up to 80 characters each.')
      return
    }
    setMatching(true)
    try {
      const { data } = await api.post('/api/jobs/ai/matches', {
        skills: entries,
        experienceYears: years === '' ? null : Number(years),
        useGemini,
      }, { timeout: 25000 })
      setResult(data)
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setMatching(false)
    }
  }

  return (
    <SectionCard title="Job matches">
      <ErrorMessage text={error} />
      <form className="grid gap-3" onSubmit={match}>
        <label>
          <span className="field-label">Your skills, separated by commas or new lines</span>
          <textarea className="input" rows={3} required maxLength={2450} value={skills}
            onChange={(event) => { setSkills(event.target.value); setUseGemini(false) }} />
        </label>
        {draftSkills ? (
          <button className="btn btn-secondary w-fit" type="button"
            onClick={() => { setSkills(draftSkills); setUseGemini(false) }}>
            Use draft skills
          </button>
        ) : null}
        <label className="max-w-xs">
          <span className="field-label">Years of relevant experience (optional)</span>
          <input className="input" type="number" min="0" max="80" step="1" value={years}
            onChange={(event) => setYears(event.target.value)} />
        </label>
        <label className="flex items-start gap-2 text-sm">
          <input className="mt-1" type="checkbox" checked={useGemini} onChange={(event) => setUseGemini(event.target.checked)} />
          Send my skills to Google Gemini for semantic retrieval.
        </label>
        <button className="btn btn-primary w-fit" disabled={matching || !skills.trim()}>
          {matching ? 'Finding matches…' : 'Find matches'}
        </button>
      </form>
      {result ? (
        <div className="mt-4 space-y-3" role="status">
          <p className="field-hint">
            {result.mode === 'semantic' ? 'Retrieved with semantic search.' : 'Retrieved by listed skills.'}
            {' '}Scores compare listed skills and any experience you entered.
          </p>
          {result.jobs.length ? result.jobs.map((job) => (
            <article className="item-card" key={job.id}>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <Link className="font-semibold text-indigo-600 hover:underline" to={`/jobs?jobId=${job.id}`}>{job.title}</Link>
                <span className="font-semibold">{job.score}% match</span>
              </div>
              <p className="mt-2 text-sm">Matched skills · {job.matchedSkills.join(', ') || 'None'}</p>
              {job.missingSkills.length ? <p className="mt-1 text-sm">Skills to build · {job.missingSkills.join(', ')}</p> : null}
              {job.meetsExperience !== null ? (
                <p className="mt-1 text-sm">{job.meetsExperience ? 'Meets listed experience' : 'Experience to build'} · {job.experienceRequired} years required</p>
              ) : null}
            </article>
          )) : <p>No open listings matched these skills.</p>}
        </div>
      ) : null}
    </SectionCard>
  )
}
