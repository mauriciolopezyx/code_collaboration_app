"use client"

import clsx from "clsx"
import { useMutation } from '@tanstack/react-query'
import { useRouter } from "next/navigation"

// v for post request error
import { Toaster } from "@/components/ui/sonner";
import { toast } from 'sonner';

export default function Page() {

    const router = useRouter()
    const username = sessionStorage.getItem("user") ?? ""
    const subSettingClasses = clsx("flex", "rounded-lg", "justify-between", "items-center", "font-bold", "text-lg", "my-2", "text-paragraph", "w-full")

    const {mutate:rpMutate} = useMutation({
        mutationFn: async () => {
            console.log("requesting reset password")
            const response = await fetch("http://localhost:8080/users/me/has-password", {
                method: "GET",
                headers: {
                    "Content-Type": "application/json"
                },
                credentials: "include"
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }
            const json = await response.json()
            return json.hasPassword
        },
        onSuccess: (hasPassword: string) => {
            router.push(`/reset-password?hasExisting=${hasPassword}`)
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Failed to register")
        }
    })

    const {mutate:logoutMutate} = useMutation({
        mutationFn: async () => {
            console.log("Attempting to log out")
            const response = await fetch("http://localhost:8080/auth/logout", {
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
            toast.success("Successfully signed out.")
        },
        onSuccess: () => {
            router.push(`/login`)
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Failed to register")
        }
    })

    function attemptPasswordReset() {
        rpMutate()
    }
    function attemptLogout() {
        logoutMutate()
    }

    return (
        <>
            <div className="text-center text-paragraph mb-4">
                {username ? 
                <>
                    <p><span className="font-bold">Username:</span> {username}</p>
                </>
                : <h2 className="italic font-semibold">Loading...</h2> }
            </div>
            <div className={subSettingClasses}>
                <button className="bg-slate-500 w-full py-2 px-8 text-white cursor-pointer rounded-lg hover:underline" onClick={attemptPasswordReset}>Reset Password</button>
            </div>
            <div className={subSettingClasses}>
                <button className="bg-slate-500 w-full py-2 px-8 text-white cursor-pointer rounded-lg hover:underline" onClick={attemptLogout} >Log Out</button>
            </div>
            
            <Toaster />
        </>
    )
}