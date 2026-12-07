import { useState } from 'react'
import SectionCard from './SectionCard'
import { ErrorMessage } from './Message'
import { api, getErrorMessage } from '../lib/api'

export default function RecruitmentAnalytics() {
  const [jobId, setJobId] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function load(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setResult(null)
    const path = `/api/applications/analytics/jobs/${jobId}`
    const params = { from: from || undefined, to: to || undefined }
    try {
      const { data } = await api.get(path, { params })
      setResult({ data, path, params, jobId })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  async function download() {
    setBusy(true)
    setError('')
    try {
      const { data } = await api.get(`${result.path}/csv`, { params: result.params, responseType: 'blob' })
      const url = URL.createObjectURL(data)
      const link = document.createElement('a')
      link.href = url
      link.download = `job-${result.jobId}-funnel.csv`
      link.click()
      setTimeout(() => URL.revokeObjectURL(url), 0)
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <SectionCard title="Recruitment analytics">
      <ErrorMessage text={error} />
      <form className="grid items-end gap-3 sm:grid-cols-4" onSubmit={load}>
        <label><span className="field-label">Job ID</span><input className="input" type="number" min="1" required value={jobId} onChange={(event) => setJobId(event.target.value)} /></label>
        <label><span className="field-label">Applied from</span><input className="input" type="date" value={from} onChange={(event) => setFrom(event.target.value)} /></label>
        <label><span className="field-label">Applied through</span><input className="input" type="date" min={from || undefined} value={to} onChange={(event) => setTo(event.target.value)} /></label>
        <button className="btn btn-primary" disabled={busy}>Load report</button>
      </form>
      {result ? (
        <div className="item-card mt-4" aria-live="polite">
          <h3 className="font-semibold">Hiring funnel for job #{result.jobId}</h3>
          <p className="mt-2">{result.data.applications} applications · {result.data.hireRate.toFixed(1)}% reached Hired</p>
          <p className="mt-1 text-sm">{result.data.averageDaysToHire === null
            ? 'Time to hire needs a recorded application and hire.'
            : `Average time to hire: ${result.data.averageDaysToHire.toFixed(1)} days across ${result.data.timeToHireSample} hires.`}</p>
          <ul className="mt-3 grid gap-1 text-sm sm:grid-cols-2">
            {Object.entries(result.data.reached).map(([stage, count]) => (
              <li key={stage} className="flex justify-between gap-3"><span className="capitalize">{stage.toLowerCase().replaceAll('_', ' ')}</span><strong>{count}</strong></li>
            ))}
          </ul>
          <button type="button" className="btn btn-secondary mt-4" onClick={download} disabled={busy}>Download CSV</button>
        </div>
      ) : null}
    </SectionCard>
  )
}
