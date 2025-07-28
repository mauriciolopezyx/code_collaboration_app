"use client"

import Link from "next/link"
import { usePathname } from "next/navigation"
import ThemeDropdown from "@/components/theme-dropdown"
import { useTheme } from "next-themes"
import { useState, useEffect } from "react"
import clsx from "clsx"

export default function Header() {

    const { theme } = useTheme()
    const [mounted, setMounted] = useState(false)

    useEffect( () => {setMounted(true)}, [])

    const pathname = usePathname()

    const linkClasses = clsx("py-2", "px-6", "rounded-md")

    return (
        <header className="flex justify-center py-[15px] font-sans dark:bg-gray-800 bg-gray-200 gap-2
        font-bold">
            <div className="flex flex-col md:flex-row items-center
        md:justify-between w-3/5 gap-4">
                <Link href="/" className="text-xl">Code Collab</Link>
                <nav className="flex gap-4 items-center">
                    <ThemeDropdown />
                    <Link href="/editor" className={`${linkClasses} ${mounted && pathname === "/editor" && theme === "dark" ? "bg-gray-700" : ""} ${mounted && pathname === "/editor" && theme === "light" ? "bg-gray-100" : ""}`} >Editor</Link>
                    <Link href="/settings" className={`${linkClasses} ${mounted && pathname === "/settings" && theme === "dark" ? "bg-gray-700" : ""} ${mounted && pathname === "/settings" && theme === "light" ? "bg-gray-100" : ""}`}>Settings</Link>
                </nav>
            </div>
        </header>
    )
}