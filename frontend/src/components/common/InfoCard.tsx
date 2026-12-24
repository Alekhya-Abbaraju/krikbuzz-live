
import type { ReactNode } from 'react'

type InfoCardProps = {
  icon: ReactNode
  title: string
  description: string
  tag: string
}

export default function InfoCard({
  icon,
  title,
  description,
  tag,
}: InfoCardProps) {
  return (
    <article className="rounded-2xl border border-white/[0.08] bg-[#101827]/80 p-5">
      <div className="mb-3 flex h-9 w-9 items-center justify-center rounded-xl bg-lime-300/10 text-lime-300">
        {icon}
      </div>

      <h3 className="text-sm font-extrabold">{title}</h3>

      <p className="mt-2 text-xs leading-5 text-slate-500">
        {description}
      </p>

      <p className="mt-4 text-[9px] font-black uppercase tracking-wider text-lime-300/70">
        {tag}
      </p>
    </article>
  )
}
