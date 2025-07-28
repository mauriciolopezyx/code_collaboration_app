"use client"

import { useMutation } from '@tanstack/react-query'
import { useRouter } from "next/navigation"
import { useEffect } from "react"

export default function AuthInitializer() {
    
    const router = useRouter()

    const {error:verifyError, mutate} = useMutation({
        mutationFn: async () => {
            console.log("Refreshing token...")
            const response = await fetch("http://localhost:8080/auth/session", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                credentials: "include"
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }
            console.log("Token successfully refreshed!")
            const json = await response.json()
            sessionStorage.setItem("user", json.username)
        },
        onError: (e: any) => {
            router.push("/login")
        }
    })

    useEffect( () => {mutate()}, [])

    return null
}