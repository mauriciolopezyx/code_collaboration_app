import type { ReactNode } from "react";
import React from "react";
import clsx from "clsx"

export default function ResetPasswordLayout({children}: {children: ReactNode}) {
    
    const mainClasses = clsx("flex", "flex-col", "justify-center", "items-center", "w-96", "rounded-lg", "shadow-md", "p-8", "bg-gray-200", "dark:bg-gray-800")
    
    return (
        <>
            <main className="w-full min-h-screen font-sans flex justify-center items-center">
                <div className={mainClasses}>
                    <h1 className="text-2xl font-bold mb-4">Reset Password</h1>
                    {children}
                </div>
            </main>
        </>
    )
}