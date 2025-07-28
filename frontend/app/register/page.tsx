'use client'

import clsx from "clsx"
import { useState } from "react"
import { LuEye, LuEyeClosed } from "react-icons/lu"
import { FcGoogle } from "react-icons/fc"
import Link from "next/link"
import { useMutation } from '@tanstack/react-query'
import { useRouter } from "next/navigation"

// v for post request error
import { Toaster } from "@/components/ui/sonner";
import { toast } from 'sonner';

export default function Page() {

    const formClasses = clsx("flex", "flex-col", "justify-center", "items-center", "w-full")
    const labelClasses = clsx("text-start", "w-full", "ml-4", "mb-1", "font-bold")
    const inputClasses = clsx("bg-white", "w-full", "border-2", "border-black", "rounded-md", "p-2", "mb-4", "bg-white", "dark:bg-gray-700", "dark:border-gray-500")
    
    const router = useRouter()

    const [loginFormData, setLoginFormData] = useState({ email: "", username: "", password: "" })
    const [showPassword, setShowPassword] = useState(false)

    function toggleVisibility() {
        setShowPassword(prev => !prev)
    }

    function handleChange(e: React.ChangeEvent<HTMLInputElement>) {
        const { name, value } = e.target
        setLoginFormData(prev => ({
            ...prev,
            [name]: value
        }))
    }

    const {isPending:submitting, isError, error, mutate} = useMutation({
        mutationFn: async () => {
            console.log("submitting with:")
            console.log(loginFormData)
            const response = await fetch("http://localhost:8080/auth/register", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                credentials: "include",
                body: JSON.stringify(loginFormData)
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }
        },
        onSuccess: () => {
            router.push(`/verify?email=${loginFormData.email}`)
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
            {isError ? <h3 className="text-red-500 text-center font-semibold pb-2">{error.message}</h3> : null}
            <form className={formClasses} onSubmit={onSubmit}>
                <label className={labelClasses} htmlFor="email">Email</label>
                <input className={inputClasses} type="email" name="email" id="email" onChange={handleChange} required value={loginFormData.email} />
                
                <label className={labelClasses} htmlFor="username">Username</label>
                <input className={inputClasses} type="text" name="username" id="username" onChange={handleChange} required value={loginFormData.username} />
                
                <label className={labelClasses} htmlFor="password">Password</label>
                <div className="w-full relative">
                    <input className="bg-white w-full border-2 border-black dark:border-gray-500 rounded-md p-2 mb-8 dark:bg-gray-700" type={showPassword ? "text" : "password"} name="password" id="password" onChange={handleChange} value={loginFormData.password} required />
                    {!showPassword ? <LuEye className="absolute right-3 top-1/3 -translate-y-3 cursor-pointer" onClick={toggleVisibility} />
                    : <LuEyeClosed className="absolute right-3 top-1/3 -translate-y-3 cursor-pointer" onClick={toggleVisibility} />
                    }
                </div>
                <button className="bg-teal-700 text-lg text-white shadow-md rounded-md py-2 font-bold w-full cursor-pointer" disabled={submitting}>Register</button>
            </form>
            {submitting ? <h2 className="mt-4 font-bold motion-preset-fade motion-duration-300">Please wait...</h2> : null}

            <div className="w-full flex items-center my-6">
                <div className="flex-grow border-t border-gray-600"></div>
                <span className="mx-4 text-gray-600 text-sm">or</span>
                <div className="flex-grow border-t border-gray-600"></div>
            </div>

            <div className={formClasses}>
                <a className="w-full" href="http://localhost:8080/oauth2/authorization/google"><button className="bg-white dark:bg-gray-700 w-full cursor-pointer text-lg shadow-md border-1 p-4 font-bold rounded-md flex justify-center gap-2 items-center"><FcGoogle />Sign up with Google</button></a>
            </div>

            <div className="bg-white dark:bg-gray-700 shadow-md rounded-md w-full text-center mt-8 py-2">
                <Link className="font-bold underline text-blue-600 dark:text-blue-200" href="/login">Already have an account?</Link>
            </div>
            <Toaster />
        </>
    )
}