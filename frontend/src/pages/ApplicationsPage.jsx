import RecruitmentAnalytics from '../components/RecruitmentAnalytics'
import { useCallback, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import SectionCard from '../components/SectionCard'
import { ErrorMessage, SuccessMessage } from '../components/Message'
import { EmptyState, ListSkeleton } from '../components/StateBlocks'
import { useConfirm } from '../components/ConfirmDialogProvider'
import { useAuth } from '../context/AuthContext'
import { api, getErrorMessage } from '../lib/api'

const hiringStages = {
  APPLIED: 'Applied',
  SCREENING: 'Screening',
  SHORTLISTED: 'Shortlisted',
  TECHNICAL_INTERVIEW: 'Technical interview',
  HR_INTERVIEW: 'HR interview',
  FINAL_REVIEW: 'Final review',
  OFFER_RELEASED: 'Offer released',
  HIRED: 'Hired',
  REJECTED: 'Rejected',
  WITHDRAWN: 'Withdrawn',
}

export default function ApplicationsPage() {
  const { role } = useAuth()
  const confirm = useConfirm()
  const [searchParams] = useSearchParams()
  const [myApplications, setMyApplications] = useState([])
  const [jobId, setJobId] = useState(() => searchParams.get('jobId') || '')
  const [updateId, setUpdateId] = useState('')
  const [status, setStatus] = useState('SHORTLISTED')
  const [applicationIdLookup, setApplicationIdLookup] = useState('')
  const [applicationsByJobId, setApplicationsByJobId] = useState('')
  const [withdrawId, setWithdrawId] = useState('')
  const [resumeApplicationId, setResumeApplicationId] = useState('')
  const [resumeFile, setResumeFile] = useState(null)
  const [resumeDownloadId, setResumeDownloadId] = useState('')
  const [isLoadingApplications, setIsLoadingApplications] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [applyMessage, setApplyMessage] = useState(null)
  const [isApplying, setIsApplying] = useState(false)
  const [history, setHistory] = useState(null)
  const [historyLoading, setHistoryLoading] = useState(false)

  const isJobSeeker = role === 'JOB_SEEKER'
  const canUpdate = role === 'RECRUITER' || role === 'ADMIN'

  const loadMine = useCallback(async () => {
    setError('')
    setIsLoadingApplications(true)
    try {
      const response = await api.get('/api/applications/my')
      setMyApplications(response.data)
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingApplications(false)
    }
  }, [])

  useEffect(() => {
    if (isJobSeeker) loadMine()
  }, [isJobSeeker, loadMine])

  async function applyToJob(event) {
    event.preventDefault()
    setApplyMessage(null)
    setIsApplying(true)
    try {
      await api.post('/api/applications', { jobId: Number(jobId) })
      setApplyMessage({ success: 'Application submitted' })
      setJobId('')
      loadMine()
    } catch (err) {
      setApplyMessage({ error: getErrorMessage(err) })
    } finally {
      setIsApplying(false)
    }
  }

  async function updateStatus(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    try {
      const { data } = await api.patch(`/api/applications/${updateId}/status`, null, {
        params: { status },
      })
      setMyApplications((items) => items.map((item) => item.id === data.id ? data : item))
      setHistory(null)
      setSuccess('Application status updated')
      setUpdateId('')
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  async function loadHistory(id) {
    setError('')
    setHistory(null)
    setHistoryLoading(true)
    try {
      const { data } = await api.get(`/api/applications/${id}/history`)
      setHistory({ id, entries: data })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setHistoryLoading(false)
    }
  }

  async function getApplicationById(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    setIsLoadingApplications(true)
    try {
      const response = await api.get(`/api/applications/${applicationIdLookup}`)
      setMyApplications(response.data ? [response.data] : [])
      setSuccess('Loaded application by ID')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingApplications(false)
    }
  }

  async function getApplicationsByJob(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    setIsLoadingApplications(true)
    try {
      const response = await api.get('/api/applications', {
        params: { jobId: Number(applicationsByJobId) },
      })
      setMyApplications(response.data)
      setSuccess('Loaded applications by job')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingApplications(false)
    }
  }

  async function uploadResume(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    if (!resumeApplicationId || !resumeFile) return
    try {
      const formData = new FormData()
      formData.append('file', resumeFile)
      await api.post(`/api/applications/${resumeApplicationId}/resume`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      setSuccess('Resume uploaded')
      setResumeFile(null)
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  async function downloadResume(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    if (!resumeDownloadId) return
    try {
      const response = await api.get(`/api/applications/${resumeDownloadId}/resume`, {
        responseType: 'blob',
      })
      const url = window.URL.createObjectURL(response.data)
      const link = document.createElement('a')
      link.href = url
      link.download = `resume-application-${resumeDownloadId}`
      link.click()
      window.URL.revokeObjectURL(url)
      setSuccess('Resume downloaded')
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  async function withdrawApplication(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    const confirmed = await confirm({
      title: `Withdraw application #${withdrawId}?`,
      message: 'The employer will no longer consider you for this role. You can reapply later if the job is still open.',
      confirmLabel: 'Withdraw application',
    })
    if (!confirmed) return
    try {
      await api.patch(`/api/applications/${withdrawId}/withdraw`)
      setSuccess('Application withdrawn')
      setWithdrawId('')
      loadMine()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  return (
    <div className="space-y-6">
      <SectionCard
        page
        title={isJobSeeker ? 'My applications' : 'Applications'}
        right={
          isJobSeeker ? (
          <button
            type="button"
            onClick={loadMine}
            className="btn btn-secondary btn-sm"
          >
            Refresh
          </button>
          ) : null
        }
      >
        <ErrorMessage text={error} />
        <SuccessMessage text={success} />

        {isLoadingApplications ? <ListSkeleton rows={3} /> : null}

        {!isLoadingApplications && myApplications.length === 0 ? (
          <EmptyState
            title={isJobSeeker ? 'No applications yet' : 'Find applicants by job'}
            message={isJobSeeker ? 'Your applications will appear here after you apply.' : 'Enter a job ID to view its applications.'}
          />
        ) : null}

        {isJobSeeker && !isLoadingApplications && myApplications.length === 0 && !error ? (
          <Link to="/jobs" className="btn btn-secondary mt-3">Browse jobs</Link>
        ) : null}

        {!isLoadingApplications && myApplications.length > 0 ? (
          <div className="mt-4 grid gap-3">
            {myApplications.map((app) => (
              <article key={app.id} className="item-card-compact">
                <p className="font-bold text-slate-900">
                  Application #{app.id} • Job #{app.jobId}
                </p>
                {app.status ? (
                  <span className="badge badge-info mt-2">
                    {hiringStages[app.status] || app.status}
                  </span>
                ) : null}
                <button type="button" className="btn btn-secondary btn-sm mt-3 block"
                  onClick={() => loadHistory(app.id)} disabled={historyLoading}>
                  View history
                </button>
              </article>
            ))}
          </div>
        ) : null}
        {historyLoading ? <p role="status" className="mt-3 text-sm">Loading application history…</p> : null}
        {history ? (
          <div className="item-card mt-3">
            <h2 className="font-semibold">Application #{history.id} history</h2>
            {history.entries.length === 0 ? <p className="mt-2 text-sm">No recorded stage changes.</p> : (
              <ol className="mt-2 space-y-1 text-sm">
                {history.entries.map((entry) => (
                  <li key={entry.id}>
                    {hiringStages[entry.nextStatus] || entry.nextStatus} · {new Date(entry.occurredAt).toLocaleString()}
                  </li>
                ))}
              </ol>
            )}
          </div>
        ) : null}

        <div className="mt-3 grid gap-3 md:grid-cols-2">
          <form className="flex gap-2" onSubmit={getApplicationById}>
            <input
              className="input flex-1"
              placeholder="Get application by ID"
              value={applicationIdLookup}
              onChange={(event) => setApplicationIdLookup(event.target.value)}
            />
            <button type="submit" className="btn btn-dark btn-sm">
              Load
            </button>
          </form>

          {canUpdate ? (
            <form className="flex gap-2" onSubmit={getApplicationsByJob}>
              <input
                className="input flex-1"
                placeholder="Get applications by Job ID"
                value={applicationsByJobId}
                onChange={(event) => setApplicationsByJobId(event.target.value)}
              />
              <button type="submit" className="btn btn-dark btn-sm">
                Load
              </button>
            </form>
          ) : null}

          <form className="flex gap-2" onSubmit={downloadResume}>
            <input
              className="input flex-1"
              placeholder="Download resume by application ID"
              value={resumeDownloadId}
              onChange={(event) => setResumeDownloadId(event.target.value)}
            />
            <button type="submit" className="btn btn-accent btn-sm">
              Download
            </button>
          </form>
        </div>
      </SectionCard>

      {canUpdate ? <RecruitmentAnalytics /> : null}

      {isJobSeeker ? (
        <SectionCard id="apply" title="Apply for a job">
          <ErrorMessage text={applyMessage?.error} />
          <SuccessMessage text={applyMessage?.success} />
          <form className="grid items-end gap-3 sm:grid-cols-[1fr_auto]" onSubmit={applyToJob}>
            <label>
              <span className="field-label">Job ID</span>
              <input
                className="input"
                inputMode="numeric"
                pattern="[0-9]+"
                required
                value={jobId}
                onChange={(event) => setJobId(event.target.value)}
              />
            </label>
            <button
              type="submit"
              disabled={isApplying}
              className="btn btn-primary"
            >
              {isApplying ? 'Submitting…' : 'Submit application'}
            </button>
          </form>

          <details className="disclosure mt-5">
            <summary>Manage an application</summary>
            <form className="mt-3 flex gap-2" onSubmit={withdrawApplication}>
              <input
                className="input flex-1"
                placeholder="Withdraw application ID"
                value={withdrawId}
                onChange={(event) => setWithdrawId(event.target.value)}
              />
              <button type="submit" className="btn btn-danger">
                Withdraw
              </button>
            </form>

            <form className="mt-3 grid gap-2 sm:grid-cols-3" onSubmit={uploadResume}>
              <input
                className="input"
                placeholder="Application ID"
                value={resumeApplicationId}
                onChange={(event) => setResumeApplicationId(event.target.value)}
              />
              <input
                type="file"
                accept=".pdf,.doc,.docx"
                onChange={(event) => setResumeFile(event.target.files?.[0] || null)}
                className="input text-sm"
              />
              <button
                type="submit"
                disabled={!resumeApplicationId || !resumeFile}
                className="btn btn-dark"
              >
                Upload Resume
              </button>
            </form>
          </details>
        </SectionCard>
      ) : null}

      {canUpdate ? (
        <SectionCard title="Update application status">
          <form className="grid gap-3 md:grid-cols-3" onSubmit={updateStatus}>
            <input
              className="input"
              placeholder="Application ID"
              required
              value={updateId}
              onChange={(event) => setUpdateId(event.target.value)}
            />
            <select
              className="input"
              value={status}
              onChange={(event) => setStatus(event.target.value)}
            >
              {Object.entries(hiringStages).filter(([value]) => value !== 'APPLIED' && value !== 'WITHDRAWN')
                .map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
            <button
              type="submit"
              className="btn btn-warning"
            >
              Update
            </button>
          </form>
        </SectionCard>
      ) : null}
    </div>
  )
}
