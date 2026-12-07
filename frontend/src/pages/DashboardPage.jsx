import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const dashboardByRole = {
  JOB_SEEKER: {
    title: 'Find your next job',
    description: 'Search for openings, save the ones you like, and track your applications.',
    primary: { to: '/jobs', label: 'Browse jobs' },
    links: [
      { to: '/applications', label: 'My applications', description: 'Check your status and manage résumés.' },
      { to: '/profile', label: 'My profile', description: 'Update your experience, skills, and preferences.' },
      { to: '/notifications', label: 'Notifications', description: 'See updates on your applications.' },
    ],
  },
  RECRUITER: {
    title: 'Hire for your team',
    description: 'Publish open roles and review candidates as they apply.',
    primary: { to: '/jobs#post-job', label: 'Post a job' },
    links: [
      { to: '/jobs', label: 'Job listings', description: 'Review and update existing postings.' },
      { to: '/applications', label: 'Review applicants', description: 'Check applications and update their status.' },
      { to: '/companies', label: 'Manage companies', description: 'Update company details and recruiter memberships.' },
    ],
  },
  ADMIN: {
    title: 'Manage TalentFlow',
    description: 'Check service health and manage the companies and accounts on the platform.',
    primary: { to: '/monitoring', label: 'Open monitoring' },
    links: [
      { to: '/profile#account-management', label: 'Manage accounts', description: 'Look up accounts and update access.' },
      { to: '/companies', label: 'Companies', description: 'Review companies and their recruiters.' },
      { to: '/jobs', label: 'Job listings', description: 'Review and manage postings.' },
    ],
  },
}

export default function DashboardPage() {
  const { role } = useAuth()
  const { title, description, primary, links } = dashboardByRole[role] || dashboardByRole.JOB_SEEKER

  return (
    <div className="space-y-8">
      <section className="welcome-panel px-6 py-10 sm:px-10 sm:py-14">
        <h1 className="page-title">{title}</h1>
        <p className="mt-3 max-w-lg leading-relaxed text-slate-600">{description}</p>
        <Link to={primary.to} className="btn btn-primary mt-6">
          {primary.label}
          <span aria-hidden="true">&rarr;</span>
        </Link>
      </section>

      <section aria-labelledby="dashboard-shortcuts">
        <h2 id="dashboard-shortcuts" className="section-title mb-4">Quick actions</h2>
        <div className="grid gap-3 md:grid-cols-3">
          {links.map((item) => (
            <Link key={item.to} to={item.to} className="item-card dashboard-link flex items-start justify-between gap-4 sm:p-5">
              <div>
                <h3 className="font-semibold">{item.label}</h3>
                <p className="mt-1 text-sm leading-relaxed text-slate-600">{item.description}</p>
              </div>
              <span aria-hidden="true" className="text-indigo-600">&rarr;</span>
            </Link>
          ))}
        </div>
      </section>
    </div>
  )
}
