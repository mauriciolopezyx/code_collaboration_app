"use client"

import { useState } from "react"
import { LuEye, LuEyeClosed } from "react-icons/lu"
import { useMutation } from '@tanstack/react-query'
import { useRouter, useSearchParams } from "next/navigation"

// v for post request error
import { Toaster } from "@/components/ui/sonner";
import { toast } from 'sonner';

import clsx from "clsx"

export default function Page() {

    const router = useRouter()
    const searchParams = useSearchParams()
    const formClasses = clsx("flex", "flex-col", "justify-center", "items-center", "w-full")
    const titleClasses = clsx("w-full", "mb-1", "font-bold", "mb-4", "text-center")

    const hasExistingPassword = searchParams.get("hasExisting") === "true"
    const conditionalTitle = hasExistingPassword ? "Enter your current and newly chosen password:" : "Since you do not have an existing password, please create one now:"

    const [showOldPassword, setShowOldPassword] = useState(false)
    const [showNewPassword, setShowNewPassword] = useState(false)
    const [oldPassword, setOldPassword] = useState("")
    const [newPassword, setNewPassword] = useState("")
    function toggleOldVisibility() {
        setShowOldPassword(prev => !prev)
    }
    function toggleNewVisibility() {
        setShowNewPassword(prev => !prev)
    }
    function handleOldChange(e: React.ChangeEvent<HTMLInputElement>) {
        const { value } = e.target
        setOldPassword(value)
    }
    function handleNewChange(e: React.ChangeEvent<HTMLInputElement>) {
        const { value } = e.target
        setNewPassword(value)
    }

    const {isPending:submitting, isError, error, mutate} = useMutation({
        mutationFn: async () => {
            console.log("submitting reset password *Attempt*")
            const response = await fetch("http://localhost:8080/users/me/reset-password", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                credentials: "include",
                body: JSON.stringify({
                    ...(hasExistingPassword && {oldPassword: oldPassword}),
                    newPassword: newPassword
                })
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }
            toast.success("Successfully reset your password!")
        },
        onSuccess: () => {
            router.push(`/settings`)
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Failed to register")
        }
    })

    function onSubmit(e: React.FormEvent) {
        e.preventDefault()
        mutate()
    }

    return (
        <>
            {isError ? <h3 className="text-red-500 text-center font-semibold pb-2 mb-2">{error.message}</h3> : null}
            <h2 className={titleClasses}>{conditionalTitle}</h2>
            <form className={formClasses} onSubmit={onSubmit}>
                {hasExistingPassword ? 
                <>
                    <label className="text-start w-full pb-1 font-semibold" htmlFor="oldPassword">Current Password</label>
                    <div className="w-full relative">
                        <input className="bg-white dark:bg-gray-700 dark:border-gray-500 w-full border-2 border-black rounded-md p-2 mb-4" type={showOldPassword ? "text" : "password"} name="oldPassword" id="oldPassword" onChange={handleOldChange} value={oldPassword} required />
                        {!showOldPassword ? <LuEye className="absolute right-3 top-1/2 -translate-y-4 cursor-pointer" onClick={toggleOldVisibility} />
                        : <LuEyeClosed className="absolute right-3 top-1/2 -translate-y-4 cursor-pointer" onClick={toggleOldVisibility} />
                        }
                    </div>
                </>
                : null
                }


                <label className="text-start w-full pb-1 font-semibold" htmlFor="newPassword">New Password</label>
                <div className="w-full relative">
                    <input className="bg-white dark:bg-gray-700 dark:border-gray-500 w-full border-2 border-black rounded-md p-2 mb-8" type={showNewPassword ? "text" : "password"} name="newPassword" id="newPassword" onChange={handleNewChange} value={newPassword} required />
                    {!showNewPassword ? <LuEye className="absolute right-3 top-1/3 -translate-y-3 cursor-pointer" onClick={toggleNewVisibility} />
                    : <LuEyeClosed className="absolute right-3 top-1/3 -translate-y-3 cursor-pointer" onClick={toggleNewVisibility} />
                    }
                </div>
                <button className="bg-teal-700 text-lg text-white shadow-md rounded-md py-2 font-bold w-full cursor-pointer" disabled={submitting}>Confirm</button>
            </form>
            <Toaster />
        </>
    )
}