'use client'

import clsx from "clsx"
import React, { useState } from "react"
import { LuEye, LuEyeClosed } from "react-icons/lu"
import { useSearchParams } from "next/navigation"

import { useMutation } from '@tanstack/react-query'
import { useRouter } from "next/navigation"

// v for post request error
import { Toaster } from "@/components/ui/sonner";
import { toast } from 'sonner';

export default function Verify() {
    
    const searchParams = useSearchParams()
    const router = useRouter()
    
    const formClasses = clsx("flex", "flex-col", "justify-center", "items-center", "w-full")
    const labelClasses = clsx("w-full", "font-bold", "mb-6", "text-center")
    
    const [showPassword, setShowPassword] = useState(false)
    function toggleVisibility() {
        setShowPassword(prev => !prev)
    }

    const [verificationCode, setVerificationCode] = useState("")
    const verificationEmail = searchParams.get("email") ?? ""

    function handleChange(e: React.ChangeEvent<HTMLInputElement>) {
        const { value } = e.target
        setVerificationCode(value)
    }

    function maskEmail(email: string) {
        const [local, domain] = email.split('@')
        if (!domain) return email
        return email[0] + '*'.repeat(local.length-1) + '@' + domain
    }

    const {isPending:submitting, isError, error:verifyError, mutate:verifyMutate} = useMutation({
        mutationFn: async () => {
            console.log("submitting verify attempt")
            const response = await fetch("http://localhost:8080/auth/verify", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                credentials: "include",
                body: JSON.stringify({
                    email: verificationEmail,
                    verificationCode: verificationCode
                })
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }
            console.log(response)
        },
        onSuccess: () => {
            router.push(`/login?verified=success`)
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Failed to verify")
        }
    })

    function onSubmit(e: React.FormEvent) {
        e.preventDefault()
        verifyMutate()
    }

    const {data:resendMessage, mutate:resendMutate} = useMutation({
        mutationFn: async () => {
            console.log("submitting resend code")
            const response = await fetch(`http://localhost:8080/auth/resend?email=${verificationEmail}`, {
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
            return "Successfully resent verification code!"
        },
        onSuccess: () => {
            console.log("successfully resent code!")
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Failed to resend code")
        }
    })

    function onResend(e: React.FormEvent) {
        e.preventDefault()
        resendMutate()
    }

    return (
        <>
            {isError ? <h3 className="text-red-500 text-center font-semibold pb-2">{verifyError.message}</h3> : null}
            {resendMessage ? <h3 className="text-green-500 text-center font-semibold pb-2">{resendMessage}</h3> : null}
            <form className={formClasses} onSubmit={onSubmit}>
                <label className={labelClasses} htmlFor="password">Enter the code that was just sent {`to ${maskEmail(verificationEmail)}`}</label>
                <div className="w-full relative">
                    <input className="w-full border-2 border-black rounded-md p-2 mb-8 bg-white dark:border-gray-500 dark:bg-gray-700" type={showPassword ? "text" : "password"} name="password" id="password" onChange={handleChange} value={verificationCode} required />
                    {!showPassword ? <LuEye className="absolute right-3 top-1/3 -translate-y-3 cursor-pointer" onClick={toggleVisibility} />
                    : <LuEyeClosed className="absolute right-3 top-1/3 -translate-y-3 cursor-pointer" onClick={toggleVisibility} />
                    }
                </div>
                <button className="bg-teal-700 text-lg text-white shadow-md rounded-md py-2 font-bold w-full cursor-pointer" disabled={submitting}>Confirm</button>
            </form>

            <div className="bg-white dark:bg-gray-700 shadow-md rounded-md w-full text-center mt-8 py-2">
                <div className="font-bold inline cursor-pointer underline text-blue-600 dark:text-blue-200" onClick={onResend}>Resend Code</div>
            </div>
            
            <Toaster />
        </>
    )
}