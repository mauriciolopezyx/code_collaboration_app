import type { ReactNode } from "react";
import React from "react";
import clsx from "clsx"

export default function EditorLayout({children}: {children: ReactNode}) {
    
    return (
        <>
            <main className="w-full p-2 min-h-screen font-sans flex flex-col justify-center items-center">
                {children}
            </main>
        </>
    )
}