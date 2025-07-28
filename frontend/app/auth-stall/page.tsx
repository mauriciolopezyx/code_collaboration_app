"use client"

import { useEffect } from "react"
import { useRouter } from "next/navigation"

export default function Page() {
  const router = useRouter()

  useEffect(() => {
    const timer = setTimeout(() => {
      router.push("/")
    }, 200)

    return () => clearTimeout(timer)
  }, [])

  return <p>Logging in...</p>
}